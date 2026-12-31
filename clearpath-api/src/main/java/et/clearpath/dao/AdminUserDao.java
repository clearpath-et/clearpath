package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.AdminUser;
import et.clearpath.model.Office;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Lists and changes user accounts for the admin screens.
 */
public class AdminUserDao {

  public List<AdminUser> list() throws SQLException {
    String sql = """
        SELECT id, university_id, full_name, email, phone, role, department_id, office_id, active
        FROM users
        ORDER BY id
        """;
    List<AdminUser> users = new ArrayList<>();
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
      while (rows.next()) {
        users.add(read(rows));
      }
    }
    return users;
  }

  public AdminUser findById(long userId) throws SQLException {
    String sql = """
        SELECT id, university_id, full_name, email, phone, role, department_id, office_id, active
        FROM users
        WHERE id = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, userId);
      try (ResultSet rows = statement.executeQuery()) {
        return rows.next() ? read(rows) : null;
      }
    }
  }

  public boolean universityIdTaken(String universityId, Long exceptUserId) throws SQLException {
    return taken("university_id", universityId, exceptUserId);
  }

  public boolean emailTaken(String email, Long exceptUserId) throws SQLException {
    return taken("email", email, exceptUserId);
  }

  public boolean departmentExists(long departmentId) throws SQLException {
    return exists("SELECT 1 FROM departments WHERE id = ?", departmentId);
  }

  public Office findOffice(long officeId) throws SQLException {
    String sql = "SELECT id, name, type FROM offices WHERE id = ?";
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, officeId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return new Office(rows.getLong("id"), rows.getString("name"), rows.getString("type"));
      }
    }
  }

  public int countActiveAdmins() throws SQLException {
    String sql = "SELECT COUNT(*) AS total FROM users WHERE role = 'ADMIN' AND active = TRUE";
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
      return rows.next() ? rows.getInt("total") : 0;
    }
  }

  public AdminUser insert(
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
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, TRUE)
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql, new String[] {"id"})) {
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
        return findById(keys.getLong(1));
      }
    }
  }

  public AdminUser update(
      long userId,
      String universityId,
      String fullName,
      String email,
      String phone,
      String passwordHash,
      String role,
      Long departmentId,
      Long officeId) throws SQLException {
    String sql = passwordHash == null
        ? """
            UPDATE users
            SET university_id = ?, email = ?, full_name = ?, phone = ?,
                role = ?, department_id = ?, office_id = ?
            WHERE id = ?
            """
        : """
            UPDATE users
            SET university_id = ?, email = ?, full_name = ?, phone = ?,
                password_hash = ?, role = ?, department_id = ?, office_id = ?
            WHERE id = ?
            """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, universityId);
      statement.setString(2, email);
      statement.setString(3, fullName);
      statement.setString(4, phone);
      int index = 5;
      if (passwordHash != null) {
        statement.setString(index++, passwordHash);
      }
      statement.setString(index++, role);
      setNullableLong(statement, index++, departmentId);
      setNullableLong(statement, index++, officeId);
      statement.setLong(index, userId);
      if (statement.executeUpdate() != 1) {
        return null;
      }
    }
    return findById(userId);
  }

  public AdminUser disable(long userId) throws SQLException {
    return setActive(userId, false);
  }

  public AdminUser enable(long userId) throws SQLException {
    return setActive(userId, true);
  }

  private AdminUser setActive(long userId, boolean active) throws SQLException {
    String sql = "UPDATE users SET active = ? WHERE id = ?";
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setBoolean(1, active);
      statement.setLong(2, userId);
      if (statement.executeUpdate() != 1) {
        return null;
      }
    }
    return findById(userId);
  }

  private boolean taken(String column, String value, Long exceptUserId) throws SQLException {
    String sql = exceptUserId == null
        ? "SELECT 1 FROM users WHERE " + column + " = ?"
        : "SELECT 1 FROM users WHERE " + column + " = ? AND id <> ?";
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, value);
      if (exceptUserId != null) {
        statement.setLong(2, exceptUserId);
      }
      try (ResultSet rows = statement.executeQuery()) {
        return rows.next();
      }
    }
  }

  private boolean exists(String sql, long id) throws SQLException {
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, id);
      try (ResultSet rows = statement.executeQuery()) {
        return rows.next();
      }
    }
  }

  private static AdminUser read(ResultSet rows) throws SQLException {
    return new AdminUser(
        rows.getLong("id"),
        rows.getString("university_id"),
        rows.getString("full_name"),
        rows.getString("email"),
        rows.getString("phone"),
        rows.getString("role"),
        rows.getObject("department_id", Long.class),
        rows.getObject("office_id", Long.class),
        rows.getBoolean("active"));
  }

  private static void setNullableLong(PreparedStatement statement, int index, Long value)
      throws SQLException {
    if (value == null) {
      statement.setNull(index, Types.BIGINT);
    } else {
      statement.setLong(index, value);
    }
  }
}
