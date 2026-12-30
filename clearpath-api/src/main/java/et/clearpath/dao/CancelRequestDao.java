package et.clearpath.dao;

import et.clearpath.model.ClearanceRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Cancels a student's request while every office step is still {@code PENDING}.
 * The request row stays in the table.
 */
public class CancelRequestDao {

  private final DecisionTransaction transaction;
  private final ClearanceRequestDao requestDao;

  public CancelRequestDao() {
    this(DecisionTransaction.pooled(), new ClearanceRequestDao());
  }

  CancelRequestDao(DecisionTransaction transaction, ClearanceRequestDao requestDao) {
    this.transaction = transaction;
    this.requestDao = requestDao;
  }

  public ClearanceRequest cancel(long requestId, long studentId) throws SQLException {
    transaction.run(connection -> {
      LockedRequest locked = lockRequest(connection, requestId);
      if (locked == null) {
        throw new RequestNotFoundException();
      }
      if (locked.studentId() != studentId) {
        throw new RequestNotFoundException();
      }
      if ("CANCELLED".equals(locked.status())) {
        throw new RequestConflictException("This clearance request is already cancelled.");
      }
      if ("COMPLETED".equals(locked.status())) {
        throw new RequestConflictException("This clearance request is no longer active.");
      }
      if (!allStepsPending(connection, requestId)) {
        throw new RequestConflictException(
            "You can cancel only while every office step is still pending.");
      }
      markCancelled(connection, requestId);
      return requestId;
    });
    ClearanceRequestDao.StoredRequest stored = requestDao.findById(requestId);
    if (stored == null) {
      throw new SQLException("The cancelled request could not be read.");
    }
    return stored.request();
  }

  private LockedRequest lockRequest(Connection connection, long requestId) throws SQLException {
    String sql = """
        SELECT id, student_id, status
        FROM clearance_requests
        WHERE id = ?
        FOR UPDATE
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return new LockedRequest(
            rows.getLong("id"), rows.getLong("student_id"), rows.getString("status"));
      }
    }
  }

  private boolean allStepsPending(Connection connection, long requestId) throws SQLException {
    String sql = """
        SELECT COUNT(*) AS total,
               COUNT(*) FILTER (WHERE status = 'PENDING') AS pending
        FROM clearance_steps
        WHERE request_id = ?
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return false;
        }
        int total = rows.getInt("total");
        return total > 0 && total == rows.getInt("pending");
      }
    }
  }

  private void markCancelled(Connection connection, long requestId) throws SQLException {
    String sql = """
        UPDATE clearance_requests
        SET status = 'CANCELLED'
        WHERE id = ? AND status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR')
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      if (statement.executeUpdate() != 1) {
        throw new RequestConflictException("This clearance request is no longer active.");
      }
    }
  }

  private record LockedRequest(long id, long studentId, String status) {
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
