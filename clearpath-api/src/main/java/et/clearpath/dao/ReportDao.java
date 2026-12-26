package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.OfficePending;
import et.clearpath.model.ReportSummary;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Counts clearance requests and pending office steps from a single read-only snapshot.
 */
public class ReportDao {

  private static final String TOTALS_SQL = """
      SELECT
        COUNT(*) FILTER (WHERE r.status <> 'DRAFT') AS total,
        COUNT(*) FILTER (
          WHERE r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR')
            AND rej.request_id IS NULL
        ) AS pending,
        COUNT(*) FILTER (
          WHERE r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR')
            AND rej.request_id IS NOT NULL
        ) AS rejected,
        COUNT(*) FILTER (WHERE r.status = 'COMPLETED') AS completed
      FROM clearance_requests r
      LEFT JOIN (
        SELECT DISTINCT request_id
        FROM clearance_steps
        WHERE status = 'REJECTED'
      ) rej ON rej.request_id = r.id
      """;

  private static final String PENDING_BY_OFFICE_SQL = """
      SELECT o.id, o.name, COUNT(r.id) AS pending
      FROM offices o
      LEFT JOIN clearance_steps s
        ON s.office_id = o.id AND s.status = 'PENDING'
      LEFT JOIN clearance_requests r
        ON r.id = s.request_id
       AND r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR')
      GROUP BY o.id, o.name
      ORDER BY o.id
      """;

  public ReportSummary summary() throws SQLException {
    try (Connection connection = DbConfig.getConnection()) {
      boolean previousAutoCommit = connection.getAutoCommit();
      boolean previousReadOnly = connection.isReadOnly();
      int previousIsolation = connection.getTransactionIsolation();
      connection.setAutoCommit(false);
      connection.setReadOnly(true);
      connection.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
      try {
        Totals totals = readTotals(connection);
        List<OfficePending> offices = pendingByOffice(connection);
        connection.commit();
        return new ReportSummary(
            totals.total(),
            totals.pending(),
            totals.rejected(),
            totals.completed(),
            offices);
      } catch (SQLException | RuntimeException exception) {
        rollbackQuietly(connection);
        throw exception;
      } finally {
        connection.setTransactionIsolation(previousIsolation);
        connection.setReadOnly(previousReadOnly);
        connection.setAutoCommit(previousAutoCommit);
      }
    }
  }

  private Totals readTotals(Connection connection) throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement(TOTALS_SQL);
         ResultSet rows = statement.executeQuery()) {
      rows.next();
      return new Totals(
          rows.getInt("total"),
          rows.getInt("pending"),
          rows.getInt("rejected"),
          rows.getInt("completed"));
    }
  }

  private List<OfficePending> pendingByOffice(Connection connection) throws SQLException {
    List<OfficePending> offices = new ArrayList<>();
    try (PreparedStatement statement = connection.prepareStatement(PENDING_BY_OFFICE_SQL);
         ResultSet rows = statement.executeQuery()) {
      while (rows.next()) {
        offices.add(new OfficePending(
            rows.getLong("id"),
            rows.getString("name"),
            rows.getInt("pending")));
      }
    }
    return offices;
  }

  private static void rollbackQuietly(Connection connection) {
    try {
      connection.rollback();
    } catch (SQLException ignored) {
      // The caller still sees the original failure.
    }
  }

  private record Totals(int total, int pending, int rejected, int completed) {
  }
}
