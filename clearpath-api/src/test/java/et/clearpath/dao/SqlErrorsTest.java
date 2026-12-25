package et.clearpath.dao;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqlErrorsTest {

  @Test
  void postgresUniqueStateIsADuplicate() {
    assertTrue(SqlErrors.uniqueViolation(new SQLException("duplicate", "23505")));
  }

  @Test
  void otherSqlErrorsAreNotDuplicates() {
    assertFalse(SqlErrors.uniqueViolation(new SQLException("down", "08001")));
  }
}
