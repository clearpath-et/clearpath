package et.clearpath.dao;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DecisionTransactionTest {

  private final List<String> calls = new ArrayList<>();

  @Test
  void commitsSuccessfulWorkAndRestoresTheConnection() throws SQLException {
    String result = transaction(false).run(connection -> "done");

    assertEquals("done", result);
    assertEquals(List.of("autoCommit=false", "commit", "autoCommit=true", "close"), calls);
  }

  @Test
  void rollsBackWhenTheWorkFails() {
    SQLException failure = new SQLException("audit insert failed");

    SQLException thrown = assertThrows(SQLException.class, () -> transaction(false).run(connection -> {
      throw failure;
    }));

    assertSame(failure, thrown);
    assertEquals(List.of("autoCommit=false", "rollback", "autoCommit=true", "close"), calls);
  }

  @Test
  void rollsBackOnAnUnexpectedError() {
    assertThrows(AssertionError.class, () -> transaction(false).run(connection -> {
      throw new AssertionError("boom");
    }));

    assertEquals(List.of("autoCommit=false", "rollback", "autoCommit=true", "close"), calls);
  }

  @Test
  void neverTurnsAutoCommitBackOnWhenRollbackFails() {
    IllegalStateException failure = new IllegalStateException("decision failed");

    assertThrows(IllegalStateException.class, () -> transaction(true).run(connection -> {
      throw failure;
    }));

    assertEquals(List.of("autoCommit=false", "rollback", "close"), calls);
    assertEquals(1, failure.getSuppressed().length);
  }

  private DecisionTransaction transaction(boolean rollbackFails) {
    Connection connection = (Connection) Proxy.newProxyInstance(
        Connection.class.getClassLoader(),
        new Class<?>[] {Connection.class},
        (self, method, args) -> {
          switch (method.getName()) {
            case "getAutoCommit":
              return true;
            case "setAutoCommit":
              calls.add("autoCommit=" + args[0]);
              return null;
            case "rollback":
              calls.add("rollback");
              if (rollbackFails) {
                throw new SQLException("connection lost");
              }
              return null;
            case "commit", "close":
              calls.add(method.getName());
              return null;
            default:
              return null;
          }
        });
    return new DecisionTransaction(() -> connection);
  }
}
