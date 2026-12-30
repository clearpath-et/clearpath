package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.Notification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Reads a user's notifications and writes new ones inside a decision transaction.
 */
public class NotificationDao {

  static final int MAX_ROWS = 100;
  static final String INSERT_SQL = """
      INSERT INTO notifications (user_id, request_id, message, is_read, created_at)
      VALUES (?, ?, ?, FALSE, NOW())
      """;

  private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  public void record(Connection connection, long userId, long requestId, String message)
      throws SQLException {
    Objects.requireNonNull(connection, "A transactional connection is required.");
    if (connection.getAutoCommit()) {
      throw new SQLException("A notification must be written inside the decision transaction.");
    }
    if (message == null || message.isBlank()) {
      throw new SQLException("A notification message is required.");
    }
    try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
      statement.setLong(1, userId);
      statement.setLong(2, requestId);
      statement.setString(3, message);
      if (statement.executeUpdate() != 1) {
        throw new SQLException("The notification could not be recorded.");
      }
    }
  }

  public List<Notification> listForUser(long userId) throws SQLException {
    String sql = """
        SELECT id, request_id, message, is_read, created_at
        FROM notifications
        WHERE user_id = ?
        ORDER BY created_at DESC, id DESC
        LIMIT ?
        """;
    List<Notification> items = new ArrayList<>();
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, userId);
      statement.setInt(2, MAX_ROWS);
      try (ResultSet rows = statement.executeQuery()) {
        while (rows.next()) {
          items.add(read(rows));
        }
      }
    }
    return items;
  }

  public int countUnread(long userId) throws SQLException {
    String sql = """
        SELECT COUNT(*) AS unread_count
        FROM notifications
        WHERE user_id = ? AND is_read = FALSE
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, userId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return 0;
        }
        return rows.getInt("unread_count");
      }
    }
  }

  public Notification markRead(long notificationId, long userId) throws SQLException {
    String sql = """
        UPDATE notifications
        SET is_read = TRUE
        WHERE id = ? AND user_id = ?
        RETURNING id, request_id, message, is_read, created_at
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, notificationId);
      statement.setLong(2, userId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return read(rows);
      }
    }
  }

  private static Notification read(ResultSet rows) throws SQLException {
    return new Notification(
        rows.getLong("id"),
        rows.getLong("request_id"),
        rows.getString("message"),
        rows.getBoolean("is_read"),
        formatTime(rows.getTimestamp("created_at")));
  }

  private static String formatTime(Timestamp value) {
    return value == null ? null : ISO.format(value.toLocalDateTime());
  }
}
