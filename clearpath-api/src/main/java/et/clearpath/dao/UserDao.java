package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Department;
import et.clearpath.model.Office;
import et.clearpath.model.PublicUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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
        ) VALUES (?, ?, ?, ?, ?, 'STUDENT', ?, TRUE)
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql, new String[] {"id"})) {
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
    }
  }

  public SessionUser findCurrentUser(long userId) throws SQLException {
    String sql = """
        SELECT u.id, u.full_name, u.role, u.active,
               d.id AS department_id, d.name AS department_name, d.code AS department_code,
               o.id AS office_id, o.name AS office_name, o.type AS office_type
        FROM users u
        LEFT JOIN departments d ON d.id = u.department_id
        LEFT JOIN offices o ON o.id = u.office_id
        WHERE u.id = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, userId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        Long departmentId = rows.getObject("department_id", Long.class);
        Long officeId = rows.getObject("office_id", Long.class);
        Department department = departmentId == null
            ? null
            : new Department(departmentId, rows.getString("department_name"), rows.getString("department_code"));
        Office office = officeId == null
            ? null
            : new Office(officeId, rows.getString("office_name"), rows.getString("office_type"));
        return new SessionUser(
            new CurrentUser(
                rows.getLong("id"),
                rows.getString("full_name"),
                rows.getString("role"),
                department,
                office),
            rows.getBoolean("active"));
      }
    }
  }

  public String findPasswordHash(long userId) throws SQLException {
    String sql = "SELECT password_hash FROM users WHERE id = ?";
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, userId);
      try (ResultSet rows = statement.executeQuery()) {
        return rows.next() ? rows.getString("password_hash") : null;
      }
    }
  }

  public boolean updatePasswordHash(long userId, String passwordHash) throws SQLException {
    String sql = "UPDATE users SET password_hash = ? WHERE id = ? AND active = TRUE";
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, passwordHash);
      statement.setLong(2, userId);
      return statement.executeUpdate() == 1;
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
                rows.getBoolean("active")),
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

  public record SessionUser(CurrentUser user, boolean active) {
  }
}
