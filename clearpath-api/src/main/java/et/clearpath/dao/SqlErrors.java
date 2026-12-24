package et.clearpath.dao;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/**
 * Postgres reports a unique clash as SQL state 23505. MySQL used a different exception type.
 */
public final class SqlErrors {

  private SqlErrors() {
  }

  public static boolean uniqueViolation(SQLException exception) {
    for (SQLException current = exception; current != null; current = current.getNextException()) {
      if ("23505".equals(current.getSQLState())
          || current instanceof SQLIntegrityConstraintViolationException) {
        return true;
      }
    }
    return false;
  }
}
