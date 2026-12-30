package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.AuditLogEntry;
import et.clearpath.model.CertificateDetails;
import et.clearpath.model.FinalizeResult;
import et.clearpath.model.RegistrarQueueItem;
import et.clearpath.service.CertificatePdfWriter;
import et.clearpath.util.CertificateCodes;
import et.clearpath.util.NotificationMessages;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Lists requests ready for or completed by the registrar and finalizes approved requests
 * with a certificate record and audit entry in one transaction.
 */
public class RegistrarDao {

  static final int MAX_ROWS = 100;
  private static final int MAX_CODE_ATTEMPTS = 6;
  private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  private final AuditLogDao auditLogDao;
  private final DecisionTransaction transaction;
  private final CertificatePdfWriter pdfWriter;
  private final NotificationDao notificationDao;

  public RegistrarDao() {
    this(new AuditLogDao());
  }

  RegistrarDao(AuditLogDao auditLogDao) {
    this(auditLogDao, DecisionTransaction.pooled());
  }

  RegistrarDao(AuditLogDao auditLogDao, DecisionTransaction transaction) {
    this(auditLogDao, transaction, CertificatePdfWriter.fromEnvironment());
  }

  RegistrarDao(
      AuditLogDao auditLogDao, DecisionTransaction transaction, CertificatePdfWriter pdfWriter) {
    this(auditLogDao, transaction, pdfWriter, new NotificationDao());
  }

  RegistrarDao(
      AuditLogDao auditLogDao,
      DecisionTransaction transaction,
      CertificatePdfWriter pdfWriter,
      NotificationDao notificationDao) {
    this.auditLogDao = auditLogDao;
    this.transaction = transaction;
    this.pdfWriter = pdfWriter;
    this.notificationDao = notificationDao;
  }

  public List<RegistrarQueueItem> listRequests(String search, String status) throws SQLException {
    String sql = """
        SELECT r.id AS request_id,
               u.full_name AS student_name,
               u.university_id,
               d.name AS department_name,
               r.type AS request_type,
               r.academic_year,
               r.status,
               r.submitted_at,
               r.completed_at,
               COUNT(s.id) FILTER (WHERE s.status = 'APPROVED') AS approved_steps,
               COUNT(s.id) AS total_steps,
               c.verification_code,
               c.issued_at
        FROM clearance_requests r
        JOIN users u ON u.id = r.student_id
        LEFT JOIN departments d ON d.id = u.department_id
        LEFT JOIN clearance_steps s ON s.request_id = r.id
        LEFT JOIN certificates c ON c.request_id = r.id
        WHERE r.status IN ('READY_FOR_REGISTRAR', 'COMPLETED')
          AND (? = 'ALL' OR r.status = ?)
          AND (? = '' OR LOWER(u.full_name) LIKE LOWER(?) ESCAPE '!'
               OR LOWER(u.university_id) LIKE LOWER(?) ESCAPE '!')
        GROUP BY r.id, u.full_name, u.university_id, d.name,
                 c.verification_code, c.issued_at
        ORDER BY CASE WHEN r.status = 'READY_FOR_REGISTRAR' THEN 0 ELSE 1 END,
                 r.completed_at DESC NULLS LAST,
                 r.submitted_at DESC NULLS LAST,
                 r.id DESC
        LIMIT ?
        """;

    List<RegistrarQueueItem> items = new ArrayList<>();
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, status);
      statement.setString(2, status);
      statement.setString(3, search);
      String pattern = "%" + escapeLike(search) + "%";
      statement.setString(4, pattern);
      statement.setString(5, pattern);
      statement.setInt(6, MAX_ROWS);
      try (ResultSet rows = statement.executeQuery()) {
        while (rows.next()) {
          items.add(new RegistrarQueueItem(
              rows.getLong("request_id"),
              rows.getString("student_name"),
              rows.getString("university_id"),
              rows.getString("department_name"),
              rows.getString("request_type"),
              rows.getString("academic_year"),
              rows.getString("status"),
              formatTime(rows.getTimestamp("submitted_at")),
              formatTime(rows.getTimestamp("completed_at")),
              rows.getInt("approved_steps"),
              rows.getInt("total_steps"),
              rows.getString("verification_code"),
              formatTime(rows.getTimestamp("issued_at"))));
        }
      }
    }
    return items;
  }

  public FinalizeResult finalizeRequest(long requestId, long registrarId, String note)
      throws SQLException {
    return transaction.run(connection -> {
      LockedRequest locked = lockRequest(connection, requestId);
      if (locked == null) {
        throw new RequestNotFoundException();
      }
      if ("COMPLETED".equals(locked.status())) {
        throw new RequestConflictException("This clearance request has already been finalized.");
      }
      if (!"READY_FOR_REGISTRAR".equals(locked.status())
          || !allFourStepsApproved(connection, requestId)) {
        throw new RequestConflictException(
            "All four office steps must be approved before final approval.");
      }

      String completedAt = markCompleted(connection, requestId);
      IssuedCertificate cert = issueCertificate(
          connection, requestId, locked.studentId(), locked.academicYear(), registrarId);
      auditLogDao.record(
          connection, AuditLogEntry.requestFinalized(registrarId, requestId, note));
      notificationDao.record(
          connection,
          locked.studentId(),
          requestId,
          NotificationMessages.completed(cert.verificationCode()));
      writeCertificatePdf(locked, cert);
      return new FinalizeResult(
          requestId, "COMPLETED", completedAt, cert.verificationCode(), cert.issuedAt());
    });
  }

  private LockedRequest lockRequest(Connection connection, long requestId) throws SQLException {
    String sql = """
        SELECT r.id, r.student_id, r.academic_year, r.status, r.type,
               u.full_name, u.university_id
        FROM clearance_requests r
        JOIN users u ON u.id = r.student_id
        WHERE r.id = ?
        FOR UPDATE OF r
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return new LockedRequest(
            rows.getLong("id"),
            rows.getLong("student_id"),
            rows.getString("academic_year"),
            rows.getString("status"),
            rows.getString("type"),
            rows.getString("full_name"),
            rows.getString("university_id"));
      }
    }
  }

  private boolean allFourStepsApproved(Connection connection, long requestId) throws SQLException {
    String sql = """
        SELECT COUNT(*) AS total_steps,
               COUNT(*) FILTER (WHERE status = 'APPROVED') AS approved_steps
        FROM clearance_steps
        WHERE request_id = ?
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return false;
        }
        int total = rows.getInt("total_steps");
        int approved = rows.getInt("approved_steps");
        return total >= 4 && total == approved;
      }
    }
  }

  private String markCompleted(Connection connection, long requestId) throws SQLException {
    String sql = """
        UPDATE clearance_requests
        SET status = 'COMPLETED', completed_at = NOW()
        WHERE id = ? AND status = 'READY_FOR_REGISTRAR'
        RETURNING completed_at
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          throw new RequestConflictException("This clearance request cannot be finalized right now.");
        }
        return formatTime(rows.getTimestamp("completed_at"));
      }
    }
  }

  private IssuedCertificate issueCertificate(
      Connection connection,
      long requestId,
      long studentId,
      String academicYear,
      long registrarId)
      throws SQLException {
    String sql = """
        INSERT INTO certificates (
          request_id, student_id, verification_code, file_path, issued_by, issued_at
        )
        VALUES (?, ?, ?, ?, ?, NOW())
        RETURNING verification_code, issued_at
        """;
    for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
      String code = CertificateCodes.next(academicYear);
      String filePath = CertificateCodes.filePath(code);
      try (PreparedStatement statement = connection.prepareStatement(sql)) {
        statement.setLong(1, requestId);
        statement.setLong(2, studentId);
        statement.setString(3, code);
        statement.setString(4, filePath);
        statement.setLong(5, registrarId);
        try (ResultSet rows = statement.executeQuery()) {
          if (rows.next()) {
            return new IssuedCertificate(
                rows.getString("verification_code"),
                formatTime(rows.getTimestamp("issued_at")));
          }
        }
      } catch (SQLException exception) {
        if (SqlErrors.uniqueViolation(exception) && isCodeCollision(exception)) {
          continue;
        }
        if (SqlErrors.uniqueViolation(exception)) {
          throw new RequestConflictException("A certificate has already been issued for this request.");
        }
        throw exception;
      }
    }
    throw new SQLException("Could not generate a unique certificate verification code.");
  }

  private void writeCertificatePdf(LockedRequest locked, IssuedCertificate cert)
      throws SQLException {
    try {
      pdfWriter.write(new CertificateDetails(
          locked.studentName(),
          locked.universityId(),
          locked.requestType(),
          locked.academicYear(),
          cert.verificationCode(),
          cert.issuedAt()));
    } catch (IOException exception) {
      throw new SQLException("Could not write the certificate PDF.", exception);
    }
  }

  private static boolean isCodeCollision(SQLException exception) {
    String message = exception.getMessage() == null ? "" : exception.getMessage().toLowerCase();
    return message.contains("uq_certificates_verification_code");
  }

  private static String escapeLike(String value) {
    return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
  }

  private static String formatTime(Timestamp value) {
    return value == null ? null : ISO.format(value.toLocalDateTime());
  }

  private record LockedRequest(
      long id,
      long studentId,
      String academicYear,
      String status,
      String requestType,
      String studentName,
      String universityId) {
  }

  private record IssuedCertificate(String verificationCode, String issuedAt) {
  }

  public static final class RequestNotFoundException extends SQLException {
    public RequestNotFoundException() {
      super("That clearance request was not found.");
    }
  }

  public static final class RequestConflictException extends SQLException {
    public RequestConflictException(String message) {
      super(message);
    }
  }
}
