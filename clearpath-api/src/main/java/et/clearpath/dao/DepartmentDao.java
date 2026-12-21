package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads departments through the connection pool.
 */
public class DepartmentDao {

  public List<Department> list() throws SQLException {
    String sql = "SELECT id, name, code FROM departments ORDER BY id";
    List<Department> departments = new ArrayList<>();
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
      while (rows.next()) {
        departments.add(new Department(
            rows.getLong("id"),
            rows.getString("name"),
            rows.getString("code")));
      }
    }
    return departments;
  }
}
