package et.clearpath.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * HikariCP pool for Neon Postgres. DAOs borrow a connection and close it so it returns to the pool.
 */
public final class DbConfig {

  private static HikariDataSource dataSource;

  private DbConfig() {
  }

  public static synchronized void start() {
    if (dataSource != null) {
      return;
    }

    DbSettings settings = DbSettings.fromEnvironment();

    HikariConfig config = new HikariConfig();
    config.setDriverClassName("org.postgresql.Driver");
    config.setJdbcUrl(settings.jdbcUrl);
    config.setUsername(settings.user);
    config.setPassword(settings.password);
    config.setMaximumPoolSize(5);
    config.setMinimumIdle(1);
    config.setPoolName("clearpath");
    config.setConnectionTimeout(25_000);
    config.setValidationTimeout(5_000);
    config.setIdleTimeout(300_000);
    config.setMaxLifetime(600_000);
    config.setKeepaliveTime(120_000);

    try {
      HikariDataSource pool = new HikariDataSource(config);
      try (Connection connection = pool.getConnection()) {
        if (!connection.isValid(2)) {
          pool.close();
          throw new SQLException("Postgres connection was not valid");
        }
      }
      dataSource = pool;
    } catch (SQLException | RuntimeException exception) {
      stop();
      throw new IllegalStateException(
          "ClearPath could not connect to Neon Postgres. Check CLEARPATH_DB_URL and the database password.",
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
}
