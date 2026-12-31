package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.CertificateDetails;
import et.clearpath.service.CertificatePdfWriter;
import et.clearpath.util.CertificateCodes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;

/**
 * Loads one issued certificate and the PDF written for it.
 */
public class CertificateDao {

  private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  private final CertificatePdfWriter pdfWriter;

  public CertificateDao() {
    this(CertificatePdfWriter.fromEnvironment());
  }

  CertificateDao(CertificatePdfWriter pdfWriter) {
    this.pdfWriter = pdfWriter;
  }

  public StoredCertificate findByRequestId(long requestId) throws SQLException {
    String sql = """
        SELECT c.student_id, c.verification_code, r.status
        FROM certificates c
        JOIN clearance_requests r ON r.id = c.request_id
        WHERE c.request_id = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return new StoredCertificate(
            rows.getLong("student_id"),
            rows.getString("verification_code"),
            rows.getString("status"));
      }
    }
  }

  public CertificateDetails findDetails(long requestId) throws SQLException {
    String sql = """
        SELECT u.full_name, u.university_id, r.type, r.academic_year, c.verification_code, c.issued_at
        FROM certificates c
        JOIN clearance_requests r ON r.id = c.request_id
        JOIN users u ON u.id = c.student_id
        WHERE c.request_id = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return new CertificateDetails(
            rows.getString("full_name"),
            rows.getString("university_id"),
            rows.getString("type"),
            rows.getString("academic_year"),
            rows.getString("verification_code"),
            formatTime(rows.getTimestamp("issued_at")));
      }
    }
  }

  public byte[] rebuildPdf(long requestId) throws SQLException, IOException {
    CertificateDetails details = findDetails(requestId);
    if (details == null || !CertificateCodes.isValid(details.verificationCode())) {
      return null;
    }
    Path file = pdfWriter.write(details);
    return Files.readAllBytes(file);
  }

  public byte[] readPdf(String verificationCode) throws IOException {
    if (!CertificateCodes.isValid(verificationCode)) {
      return null;
    }
    Path directory = pdfWriter.directory().toAbsolutePath().normalize();
    Path file = directory.resolve(verificationCode + ".pdf").normalize();
    if (!file.startsWith(directory) || !Files.isRegularFile(file)) {
      return null;
    }
    return Files.readAllBytes(file);
  }

  private static String formatTime(Timestamp value) {
    return value == null ? null : ISO.format(value.toLocalDateTime());
  }

  public record StoredCertificate(long studentId, String verificationCode, String requestStatus) {
  }
}
