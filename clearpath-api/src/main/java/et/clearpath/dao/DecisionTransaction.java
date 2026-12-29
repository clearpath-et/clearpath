package et.clearpath.dao;

import et.clearpath.config.DbConfig;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Runs one clearance decision and its audit row in a single database transaction.
 * Everything commits together, or everything rolls back together.
 */
final class DecisionTransaction {

  private final ConnectionSource source;

  DecisionTransaction(ConnectionSource source) {
    this.source = Objects.requireNonNull(source, "A connection source is required.");
  }

  static DecisionTransaction pooled() {
    return new DecisionTransaction(DbConfig::getConnection);
  }

  <T> T run(Work<T> work) throws SQLException {
    try (Connection connection = source.open()) {
      boolean previousAutoCommit = connection.getAutoCommit();
      connection.setAutoCommit(false);
      T result;
      try {
        result = work.apply(connection);
        connection.commit();
      } catch (SQLException | RuntimeException | Error failure) {
        try {
          connection.rollback();
          connection.setAutoCommit(previousAutoCommit);
        } catch (SQLException cleanupFailure) {
          // Leave auto-commit off so closing the connection discards the open work.
          failure.addSuppressed(cleanupFailure);
        }
        throw failure;
      }
      restoreQuietly(connection, previousAutoCommit);
      return result;
    }
  }

  private static void restoreQuietly(Connection connection, boolean autoCommit) {
    try {
      connection.setAutoCommit(autoCommit);
    } catch (SQLException ignored) {
      // The decision is already committed, and the pool resets the connection on close.
    }
  }

  @FunctionalInterface
  interface ConnectionSource {
    Connection open() throws SQLException;
  }

  @FunctionalInterface
  interface Work<T> {
    T apply(Connection connection) throws SQLException;
  }
}
