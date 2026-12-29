package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.AdminUserItem;
import et.clearpath.model.PublicUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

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

  public boolean officeExists(long officeId) throws SQLException {
    return exists("SELECT 1 FROM offices WHERE id = ?", officeId);
  }

  public List<AdminUserItem> listAllUsers() throws SQLException {
    String sql = """
        SELECT u.id,
               u.university_id,
               u.full_name,
               u.email,
               u.phone,
               u.role,
               u.office_id,
               o.name AS office_name,
               u.department_id,
               d.name AS department_name,
               u.active
        FROM users u
        LEFT JOIN offices o ON o.id = u.office_id
        LEFT JOIN departments d ON d.id = u.department_id
        ORDER BY u.id DESC
        """;
    List<AdminUserItem> users = new ArrayList<>();
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
      while (rows.next()) {
        users.add(mapAdminUser(rows));
      }
    }
    return users;
  }

  public AdminUserItem findAdminUserById(long userId) throws SQLException {
    String sql = """
        SELECT u.id,
               u.university_id,
               u.full_name,
               u.email,
               u.phone,
               u.role,
               u.office_id,
               o.name AS office_name,
               u.department_id,
               d.name AS department_name,
               u.active
        FROM users u
        LEFT JOIN offices o ON o.id = u.office_id
        LEFT JOIN departments d ON d.id = u.department_id
        WHERE u.id = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, userId);
      try (ResultSet rows = statement.executeQuery()) {
        return rows.next() ? mapAdminUser(rows) : null;
      }
    }
  }

  public AdminUserItem insertUser(
      String universityId,
      String fullName,
      String email,
      String phone,
      String passwordHash,
      String role,
      Long departmentId,
      Long officeId) throws SQLException {
    String sql = """
        INSERT INTO users (
          university_id, email, full_name, phone, password_hash, role, department_id, office_id, active
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, universityId);
      statement.setString(2, email);
      statement.setString(3, fullName);
      statement.setString(4, phone);
      statement.setString(5, passwordHash);
      statement.setString(6, role);
      setNullableLong(statement, 7, departmentId);
      setNullableLong(statement, 8, officeId);
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        keys.next();
        return findAdminUserById(keys.getLong(1));
      }
    }
  }

  public AdminUserItem updateActive(long userId, boolean active) throws SQLException {
    String sql = "UPDATE users SET active = ? WHERE id = ?";
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setInt(1, active ? 1 : 0);
      statement.setLong(2, userId);
      int updated = statement.executeUpdate();
      if (updated == 0) {
        return null;
      }
    }
    return findAdminUserById(userId);
  }

  private static void setNullableLong(PreparedStatement statement, int index, Long value)
      throws SQLException {
    if (value == null) {
      statement.setNull(index, Types.BIGINT);
    } else {
      statement.setLong(index, value);
    }
  }

  private static AdminUserItem mapAdminUser(ResultSet rows) throws SQLException {
    long rawOfficeId = rows.getLong("office_id");
    Long officeId = rows.wasNull() ? null : rawOfficeId;
    long rawDepartmentId = rows.getLong("department_id");
    Long departmentId = rows.wasNull() ? null : rawDepartmentId;
    return new AdminUserItem(
        rows.getLong("id"),
        rows.getString("university_id"),
        rows.getString("full_name"),
        rows.getString("email"),
        rows.getString("phone"),
        rows.getString("role"),
        officeId,
        rows.getString("office_name"),
        departmentId,
        rows.getString("department_name"),
        rows.getInt("active") == 1);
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
        return new PublicUser(keys.getLong(1), universityId, fullName, email, "STUDENT", true);
      }
    }
  }

  public Account findForLogin(String login) throws SQLException {
    String sql = """
        SELECT id, university_id, full_name, email, role, active, password_hash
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
        return new Account(
            new PublicUser(
                rows.getLong("id"),
                rows.getString("university_id"),
                rows.getString("full_name"),
                rows.getString("email"),
                rows.getString("role"),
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
