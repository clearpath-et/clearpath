package et.clearpath.dao;

import et.clearpath.model.AuditLogEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Objects;

/**
 * Inserts rows into {@code audit_log} using the caller's open transactional connection.
 * If the surrounding decision transaction rolls back, the audit row rolls back with it.
 */
public class AuditLogDao {

  static final String INSERT_SQL = """
      INSERT INTO audit_log (actor_id, action, entity_type, entity_id, detail, created_at)
      VALUES (?, ?, ?, ?, ?, NOW())
      """;

  public void record(Connection connection, AuditLogEntry entry) throws SQLException {
    Objects.requireNonNull(connection, "A transactional connection is required.");
    Objects.requireNonNull(entry, "An audit log entry is required.");
    if (connection.getAutoCommit()) {
      throw new SQLException("An audit log row must be written inside the decision transaction.");
    }
    try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
      if (entry.actorId() == null) {
        statement.setNull(1, Types.BIGINT);
      } else {
        statement.setLong(1, entry.actorId());
      }
      statement.setString(2, entry.action());
      statement.setString(3, entry.entityType());
      statement.setLong(4, entry.entityId());
      if (entry.detail() == null) {
        statement.setNull(5, Types.VARCHAR);
      } else {
        statement.setString(5, entry.detail());
      }
      if (statement.executeUpdate() != 1) {
        throw new SQLException("The audit log row could not be recorded.");
      }
    }
  }
}
