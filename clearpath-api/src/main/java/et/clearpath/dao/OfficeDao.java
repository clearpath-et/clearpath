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
}
