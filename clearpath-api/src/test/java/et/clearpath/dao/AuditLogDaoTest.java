package et.clearpath.dao;

import et.clearpath.model.AuditLogEntry;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditLogDaoTest {

  @Test
  void insertsAuditRowUsingCallerTransactionWithoutCommittingOrClosing() throws SQLException {
    Map<Integer, Object> params = new HashMap<>();
    AtomicBoolean committed = new AtomicBoolean();
    AtomicBoolean closed = new AtomicBoolean();
    AtomicBoolean sqlMatched = new AtomicBoolean();

    PreparedStatement statement = proxyStatement(params, 1);
    Connection connection = proxyConnection(statement, sqlMatched, committed, closed);

    AuditLogEntry entry = AuditLogEntry.stepApproved(2L, 42L, "Library", "Cleared");
    new AuditLogDao().record(connection, entry);

    assertTrue(sqlMatched.get());
    assertEquals(2L, params.get(1));
    assertEquals(AuditLogEntry.ACTION_STEP_APPROVED, params.get(2));
    assertEquals(AuditLogEntry.ENTITY_CLEARANCE_STEP, params.get(3));
    assertEquals(42L, params.get(4));
    assertEquals("Library step approved. Note: Cleared", params.get(5));
    assertFalse(committed.get());
    assertFalse(closed.get());
  }

  @Test
  void writesSqlNullsWhenActorOrDetailAreAbsent() throws SQLException {
    Map<Integer, Object> params = new HashMap<>();
    PreparedStatement statement = proxyStatement(params, 1);
    Connection connection = proxyConnection(
        statement, new AtomicBoolean(), new AtomicBoolean(), new AtomicBoolean());

    AuditLogEntry entry = new AuditLogEntry(
        null, AuditLogEntry.ACTION_STEP_APPROVED, AuditLogEntry.ENTITY_CLEARANCE_STEP, 5L, null);
    new AuditLogDao().record(connection, entry);

    assertEquals("NULL:" + Types.BIGINT, params.get(1));
    assertEquals("NULL:" + Types.VARCHAR, params.get(5));
  }

  @Test
  void throwsWhenNoRowIsInsertedSoCallerTransactionRollsBack() {
    PreparedStatement statement = proxyStatement(new HashMap<>(), 0);
    Connection connection = proxyConnection(
        statement, new AtomicBoolean(), new AtomicBoolean(), new AtomicBoolean());

    AuditLogEntry entry = AuditLogEntry.stepRejected(2L, 42L, "Library", "Book overdue");
    assertThrows(SQLException.class, () -> new AuditLogDao().record(connection, entry));
  }

  @Test
  void refusesToWriteOutsideATransaction() {
    Map<Integer, Object> params = new HashMap<>();
    AtomicBoolean sqlMatched = new AtomicBoolean();
    Connection inner = proxyConnection(
        proxyStatement(params, 1), sqlMatched, new AtomicBoolean(), new AtomicBoolean());
    Connection autoCommit = (Connection) Proxy.newProxyInstance(
        Connection.class.getClassLoader(),
        new Class<?>[] { Connection.class },
        (proxy, method, args) -> "getAutoCommit".equals(method.getName())
            ? true
            : method.invoke(inner, args));

    AuditLogEntry entry = AuditLogEntry.stepApproved(2L, 42L, "Library", null);
    assertThrows(SQLException.class, () -> new AuditLogDao().record(autoCommit, entry));
    assertFalse(sqlMatched.get());
  }

  @Test
  void rejectsNullConnectionOrEntry() {
    AuditLogDao dao = new AuditLogDao();
    AuditLogEntry entry = AuditLogEntry.stepApproved(2L, 42L, "Library", null);
    Connection connection = proxyConnection(
        proxyStatement(new HashMap<>(), 1),
        new AtomicBoolean(),
        new AtomicBoolean(),
        new AtomicBoolean());

    assertThrows(NullPointerException.class, () -> dao.record(null, entry));
    assertThrows(NullPointerException.class, () -> dao.record(connection, null));
  }

  private static PreparedStatement proxyStatement(Map<Integer, Object> params, int updateCount) {
    return (PreparedStatement) Proxy.newProxyInstance(
        PreparedStatement.class.getClassLoader(),
        new Class<?>[] { PreparedStatement.class },
        (proxy, method, args) -> switch (method.getName()) {
          case "setLong", "setString" -> {
            params.put((Integer) args[0], args[1]);
            yield null;
          }
          case "setNull" -> {
            params.put((Integer) args[0], "NULL:" + args[1]);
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
      AtomicBoolean closed) {
    return (Connection) Proxy.newProxyInstance(
        Connection.class.getClassLoader(),
        new Class<?>[] { Connection.class },
        (proxy, method, args) -> switch (method.getName()) {
          case "prepareStatement" -> {
            sqlMatched.set(AuditLogDao.INSERT_SQL.equals(args[0]));
            yield statement;
          }
          case "commit" -> {
            committed.set(true);
            yield null;
          }
          case "close" -> {
            closed.set(true);
            yield null;
          }
          default -> defaultValue(method.getReturnType());
        });
  }

  private static Object defaultValue(Class<?> type) {
    if (type == boolean.class) return false;
    if (type == int.class) return 0;
    if (type == long.class) return 0L;
    return null;
  }
}
