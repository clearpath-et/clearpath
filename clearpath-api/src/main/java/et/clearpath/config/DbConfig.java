package et.clearpath.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * HikariCP pool. DAOs borrow a connection and close it so it returns to the pool.
 */
public final class DbConfig {

  private static HikariDataSource dataSource;

  private DbConfig() {
  }

  public static synchronized void start() {
    if (dataSource != null) {
      return;
    }

    String url = required("CLEARPATH_DB_URL");
    String user = required("CLEARPATH_DB_USER");
    String password = password();

    HikariConfig config = new HikariConfig();
    config.setDriverClassName("com.mysql.cj.jdbc.Driver");
    config.setJdbcUrl(url);
    config.setUsername(user);
    config.setPassword(password);
    config.setMaximumPoolSize(10);
    config.setPoolName("clearpath");
    config.setConnectionTimeout(5_000);

    try {
      HikariDataSource pool = new HikariDataSource(config);
      try (Connection connection = pool.getConnection()) {
        if (!connection.isValid(2)) {
          pool.close();
          throw new SQLException("MySQL connection was not valid");
        }
      }
      dataSource = pool;
    } catch (SQLException | RuntimeException exception) {
      stop();
      throw new IllegalStateException(
          "ClearPath could not connect to MySQL. Check CLEARPATH_DB_URL, CLEARPATH_DB_USER, and CLEARPATH_DB_PASSWORD.",
          exception);
    }
  }

  public static Connection getConnection() throws SQLException {
    if (dataSource == null) {
      throw new IllegalStateException("Database pool is not started");
    }
    return dataSource.getConnection();
  }

  public static synchronized void stop() {
    if (dataSource != null) {
      dataSource.close();
      dataSource = null;
    }
  }

  private static String required(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing environment variable " + name);
    }
    return value;
  }

  private static String password() {
    String value = System.getenv("CLEARPATH_DB_PASSWORD");
    if (value == null) {
      throw new IllegalStateException("Missing environment variable CLEARPATH_DB_PASSWORD");
    }
    return value;
  }
}
