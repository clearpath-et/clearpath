package et.clearpath.dao;

import et.clearpath.config.DbConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Reads the student who owns a clearance request so a decision email can be sent.
 */
public class StudentMailDao {

  public StudentContact findByRequestId(long requestId) throws SQLException {
    String sql = """
        SELECT u.email, u.full_name
        FROM clearance_requests r
        JOIN users u ON u.id = r.student_id
        WHERE r.id = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return new StudentContact(rows.getString("email"), rows.getString("full_name"));
      }
    }
  }

  public record StudentContact(String email, String fullName) {
  }
}
