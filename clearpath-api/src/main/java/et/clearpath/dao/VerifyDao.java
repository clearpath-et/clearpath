package et.clearpath.dao;

import et.clearpath.config.DbConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;

/**
 * Looks up one certificate by its exact verification code.
 */
public class VerifyDao {

  private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  public IssuedCertificate findByCode(String verificationCode) throws SQLException {
    String sql = """
        SELECT u.full_name, c.issued_at
        FROM certificates c
        JOIN users u ON u.id = c.student_id
        WHERE c.verification_code = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, verificationCode);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return new IssuedCertificate(
            rows.getString("full_name"),
            formatTime(rows.getTimestamp("issued_at")));
      }
    }
  }

  private static String formatTime(Timestamp value) {
    return value == null ? null : ISO.format(value.toLocalDateTime());
  }

  public record IssuedCertificate(String studentName, String issuedAt) {
  }
}
