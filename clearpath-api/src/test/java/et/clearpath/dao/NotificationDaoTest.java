package et.clearpath.dao;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationDaoTest {

  @Test
  void insertsANotificationInsideTheCallerTransaction() throws SQLException {
    Map<Integer, Object> params = new HashMap<>();
    AtomicBoolean committed = new AtomicBoolean();
    AtomicBoolean sqlMatched = new AtomicBoolean();
    Connection connection = proxyConnection(proxyStatement(params, 1), sqlMatched, committed, false);

    new NotificationDao().record(connection, 7L, 4L, "Library rejected your clearance: Unreturned item");

    assertTrue(sqlMatched.get());
    assertEquals(7L, params.get(1));
    assertEquals(4L, params.get(2));
    assertEquals("Library rejected your clearance: Unreturned item", params.get(3));
    assertFalse(committed.get());
  }

  @Test
  void refusesToWriteOutsideATransaction() {
    AtomicBoolean sqlMatched = new AtomicBoolean();
    Connection connection = proxyConnection(
        proxyStatement(new HashMap<>(), 1), sqlMatched, new AtomicBoolean(), true);

    assertThrows(
        SQLException.class,
        () -> new NotificationDao().record(connection, 7L, 4L, "Library approved your clearance."));
    assertFalse(sqlMatched.get());
  }

  private static PreparedStatement proxyStatement(Map<Integer, Object> params, int updateCount) {
    return (PreparedStatement) Proxy.newProxyInstance(
        PreparedStatement.class.getClassLoader(),
        new Class<?>[] {PreparedStatement.class},
        (proxy, method, args) -> switch (method.getName()) {
          case "setLong", "setString" -> {
            params.put((Integer) args[0], args[1]);
            yield null;
          }
          case "executeUpdate" -> updateCount;
          case "close" -> null;
          default -> defaultValue(method.getReturnType());
        });
  }

  private static Connection proxyConnection(
      PreparedStatement statement,
      AtomicBoolean sqlMatched,
      AtomicBoolean committed,
      boolean autoCommit) {
    return (Connection) Proxy.newProxyInstance(
        Connection.class.getClassLoader(),
        new Class<?>[] {Connection.class},
        (proxy, method, args) -> switch (method.getName()) {
          case "getAutoCommit" -> autoCommit;
          case "prepareStatement" -> {
            sqlMatched.set(NotificationDao.INSERT_SQL.equals(args[0]));
            yield statement;
          }
          case "commit" -> {
            committed.set(true);
            yield null;
          }
          case "close" -> null;
          default -> defaultValue(method.getReturnType());
        });
  }

  private static Object defaultValue(Class<?> type) {
    if (type == boolean.class) {
      return false;
    }
    if (type == int.class) {
      return 0;
    }
    if (type == long.class) {
      return 0L;
    }
    return null;
  }
}
