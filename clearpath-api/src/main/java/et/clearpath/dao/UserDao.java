package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.PublicUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;

/**
 * Reads and creates student accounts.
 */
public class UserDao {

  public boolean universityIdTaken(String universityId) throws SQLException {
    return exists("SELECT 1 FROM users WHERE university_id = ?", universityId);
  }

  public boolean emailTaken(String email) throws SQLException {
    return exists("SELECT 1 FROM users WHERE email = ?", email);
  }

  public boolean departmentExists(long departmentId) throws SQLException {
    return exists("SELECT 1 FROM departments WHERE id = ?", departmentId);
  }

  public PublicUser insertStudent(
      String universityId,
      String fullName,
      String email,
      String phone,
      String passwordHash,
      long departmentId) throws SQLException {
    String sql = """
        INSERT INTO users (
          university_id, email, full_name, phone, password_hash, role, department_id, active
        ) VALUES (?, ?, ?, ?, ?, 'STUDENT', ?, 1)
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, universityId);
      statement.setString(2, email);
      statement.setString(3, fullName);
      statement.setString(4, phone);
      statement.setString(5, passwordHash);
      statement.setLong(6, departmentId);
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        keys.next();
        return new PublicUser(
            keys.getLong(1),
            universityId,
            fullName,
            email,
            phone,
            "STUDENT",
            departmentId,
            true);
      }
    } catch (SQLIntegrityConstraintViolationException exception) {
      throw exception;
    }
  }

  public Account findForLogin(String login) throws SQLException {
    String sql = """
        SELECT id, university_id, full_name, email, phone, role, department_id, active, password_hash
        FROM users
        WHERE university_id = ? OR email = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, login);
      statement.setString(2, login);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        Long departmentId = rows.getObject("department_id", Long.class);
        return new Account(
            new PublicUser(
                rows.getLong("id"),
                rows.getString("university_id"),
                rows.getString("full_name"),
                rows.getString("email"),
                rows.getString("phone"),
                rows.getString("role"),
                departmentId,
                rows.getInt("active") == 1),
            rows.getString("password_hash"));
      }
    }
  }

  private boolean exists(String sql, Object value) throws SQLException {
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setObject(1, value);
      try (ResultSet rows = statement.executeQuery()) {
        return rows.next();
      }
    }
  }

  public record Account(PublicUser user, String passwordHash) {
  }
}
