package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.Office;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads offices through the connection pool.
 */
public class OfficeDao {

  public List<Office> list() throws SQLException {
    String sql = "SELECT id, name, type FROM offices ORDER BY id";
    List<Office> offices = new ArrayList<>();

    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
      while (rows.next()) {
        offices.add(new Office(
            rows.getLong("id"),
            rows.getString("name"),
            rows.getString("type")));
      }
    }

    return offices;
  }

  public boolean nameTaken(String name) throws SQLException {
    return exists("SELECT 1 FROM offices WHERE LOWER(name) = LOWER(?)", name);
  }

  public boolean typeTaken(String type) throws SQLException {
    return exists("SELECT 1 FROM offices WHERE type = ?", type);
  }

  public Office insert(String name, String type) throws SQLException {
    String sql = "INSERT INTO offices (name, type) VALUES (?, ?)";
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql, new String[] {"id"})) {
      statement.setString(1, name);
      statement.setString(2, type);
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        if (!keys.next()) {
          throw new SQLException("The office id was not created.");
        }
        return new Office(keys.getLong(1), name, type);
      }
    }
  }

  private boolean exists(String sql, String value) throws SQLException {
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, value);
      try (ResultSet rows = statement.executeQuery()) {
        return rows.next();
      }
    }
  }
}
