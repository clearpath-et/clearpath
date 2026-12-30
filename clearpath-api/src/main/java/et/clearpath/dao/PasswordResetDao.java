package et.clearpath.dao;

import et.clearpath.config.DbConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * Stores hashed password-reset tokens. The raw token is never written.
 */
public class PasswordResetDao {

  public ResetAccount findActiveAccount(String login) throws SQLException {
    String sql = """
        SELECT id, email, active
        FROM users
        WHERE university_id = ? OR email = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, login);
      statement.setString(2, login);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next() || !rows.getBoolean("active")) {
          return null;
        }
        return new ResetAccount(rows.getLong("id"), rows.getString("email"));
      }
    }
  }

  public void replaceOpenTokens(long userId, String tokenHash, Instant expiresAt)
      throws SQLException {
    try (Connection connection = DbConfig.getConnection()) {
      boolean previousAutoCommit = connection.getAutoCommit();
      connection.setAutoCommit(false);
      try {
        closeOpenTokens(connection, userId);
        insertToken(connection, userId, tokenHash, expiresAt);
        connection.commit();
      } catch (SQLException | RuntimeException exception) {
        rollbackQuietly(connection);
        throw exception;
      } finally {
        connection.setAutoCommit(previousAutoCommit);
      }
    }
  }

  public StoredToken findByHash(String tokenHash) throws SQLException {
    String sql = """
        SELECT id, user_id, expires_at, used_at
        FROM password_reset_tokens
        WHERE token_hash = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, tokenHash);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        Timestamp usedAt = rows.getTimestamp("used_at");
        return new StoredToken(
            rows.getLong("id"),
            rows.getLong("user_id"),
            rows.getTimestamp("expires_at").toInstant(),
            usedAt == null ? null : usedAt.toInstant());
      }
    }
  }

  public boolean consumeAndSetPassword(long tokenId, long userId, String passwordHash)
      throws SQLException {
    try (Connection connection = DbConfig.getConnection()) {
      boolean previousAutoCommit = connection.getAutoCommit();
      connection.setAutoCommit(false);
      try {
        if (!markUsed(connection, tokenId)) {
          connection.rollback();
          return false;
        }
        updatePassword(connection, userId, passwordHash);
        closeOpenTokens(connection, userId);
        connection.commit();
        return true;
      } catch (SQLException | RuntimeException exception) {
        rollbackQuietly(connection);
        throw exception;
      } finally {
        connection.setAutoCommit(previousAutoCommit);
      }
    }
  }

  private static void closeOpenTokens(Connection connection, long userId) throws SQLException {
    String sql = """
        UPDATE password_reset_tokens
        SET used_at = NOW()
        WHERE user_id = ? AND used_at IS NULL
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, userId);
      statement.executeUpdate();
    }
  }

  private static void insertToken(
      Connection connection, long userId, String tokenHash, Instant expiresAt) throws SQLException {
    String sql = """
        INSERT INTO password_reset_tokens (user_id, token_hash, expires_at)
        VALUES (?, ?, ?)
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, userId);
      statement.setString(2, tokenHash);
      statement.setTimestamp(3, Timestamp.from(expiresAt));
      if (statement.executeUpdate() != 1) {
        throw new SQLException("The reset token could not be saved.");
      }
    }
  }

  private static boolean markUsed(Connection connection, long tokenId) throws SQLException {
    String sql = """
        UPDATE password_reset_tokens
        SET used_at = NOW()
        WHERE id = ? AND used_at IS NULL AND expires_at > NOW()
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, tokenId);
      return statement.executeUpdate() == 1;
    }
  }

  private static void updatePassword(Connection connection, long userId, String passwordHash)
      throws SQLException {
    String sql = "UPDATE users SET password_hash = ? WHERE id = ? AND active = TRUE";
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, passwordHash);
      statement.setLong(2, userId);
      if (statement.executeUpdate() != 1) {
        throw new SQLException("The password could not be updated.");
      }
    }
  }

  private static void rollbackQuietly(Connection connection) {
    try {
      connection.rollback();
    } catch (SQLException ignored) {
      // The caller still sees the original failure.
    }
  }

  public record ResetAccount(long userId, String email) {
  }

  public record StoredToken(long id, long userId, Instant expiresAt, Instant usedAt) {
  }
}
