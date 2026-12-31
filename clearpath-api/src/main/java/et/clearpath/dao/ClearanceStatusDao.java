package et.clearpath.dao;

import et.clearpath.service.ClearanceService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the office steps on a request and writes the status chosen by {@link ClearanceService}.
 * Call this on the same connection as the approval, rejection, or re-check.
 */
public class ClearanceStatusDao {

  private final ClearanceService clearanceService;

  public ClearanceStatusDao() {
    this(new ClearanceService());
  }

  ClearanceStatusDao(ClearanceService clearanceService) {
    this.clearanceService = clearanceService;
  }

  public String sync(Connection connection, long requestId, String currentStatus)
      throws SQLException {
    List<String> stepStatuses = readStepStatuses(connection, requestId);
    String nextStatus = clearanceService.nextRequestStatus(currentStatus, stepStatuses);
    if (nextStatus != null && !nextStatus.equals(currentStatus)) {
      updateRequestStatus(connection, requestId, nextStatus);
    }
    return nextStatus;
  }

  private List<String> readStepStatuses(Connection connection, long requestId) throws SQLException {
    String sql = """
        SELECT status
        FROM clearance_steps
        WHERE request_id = ?
        ORDER BY id
        """;
    List<String> statuses = new ArrayList<>();
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        while (rows.next()) {
          statuses.add(rows.getString("status"));
        }
      }
    }
    return statuses;
  }

  private void updateRequestStatus(Connection connection, long requestId, String status)
      throws SQLException {
    String sql = """
        UPDATE clearance_requests
        SET status = ?
        WHERE id = ?
          AND status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR')
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, status);
      statement.setLong(2, requestId);
      if (statement.executeUpdate() != 1) {
        throw new SQLException("The request status could not be updated.");
      }
    }
  }
}
