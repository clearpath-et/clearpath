package et.clearpath.dao;

import et.clearpath.model.ReportSummary;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReportDaoTest {

  @Test
  void readsTotalsAndOfficesFromOneQuery() throws SQLException {
    List<String> queries = new ArrayList<>();
    Connection connection = connection(queries, List.of(
        row(1L, "Library", 4),
        row(5L, "Registrar", 2)));

    ReportSummary summary = new ReportDao().summary(connection);

    assertEquals(List.of(ReportDao.SUMMARY_SQL), queries);
    assertEquals(10, summary.getTotal());
    assertEquals(5, summary.getPending());
    assertEquals(2, summary.getRejected());
    assertEquals(3, summary.getCompleted());
    assertEquals(2, summary.getOffices().size());
    assertEquals("Registrar", summary.getOffices().get(1).getName());
    assertEquals(2, summary.getOffices().get(1).getPending());
  }

  @Test
  void returnsNoOfficesWhenTheOfficeColumnsAreNull() throws SQLException {
    Connection connection = connection(new ArrayList<>(), List.of(row(null, null, null)));

    ReportSummary summary = new ReportDao().summary(connection);

    assertEquals(10, summary.getTotal());
    assertEquals(List.of(), summary.getOffices());
  }

  @Test
  void failsWhenTheQueryReturnsNothing() {
    Connection connection = connection(new ArrayList<>(), List.of());

    assertThrows(SQLException.class, () -> new ReportDao().summary(connection));
  }

  private static Map<String, Object> row(Long officeId, String officeName, Integer officePending) {
    Map<String, Object> row = new HashMap<>();
    row.put("total", 10);
    row.put("pending", 5);
    row.put("rejected", 2);
    row.put("completed", 3);
    row.put("office_id", officeId);
    row.put("office_name", officeName);
    row.put("office_pending", officePending);
    return row;
  }

  private static Connection connection(List<String> queries, List<Map<String, Object>> rows) {
    ResultSet resultSet = resultSet(rows);
    PreparedStatement statement = proxy(PreparedStatement.class, (name, args) ->
        "executeQuery".equals(name) ? resultSet : null);
    return proxy(Connection.class, (name, args) -> {
      if ("prepareStatement".equals(name)) {
        queries.add((String) args[0]);
        return statement;
      }
      return null;
    });
  }

  private static ResultSet resultSet(List<Map<String, Object>> rows) {
    int[] index = {-1};
    boolean[] wasNull = {false};
    return proxy(ResultSet.class, (name, args) -> {
      switch (name) {
        case "next":
          index[0]++;
          return index[0] < rows.size();
        case "wasNull":
          return wasNull[0];
        case "getInt", "getLong", "getString":
          Object value = rows.get(index[0]).get((String) args[0]);
          wasNull[0] = value == null;
          if ("getString".equals(name)) {
            return value;
          }
          long number = value == null ? 0 : ((Number) value).longValue();
          return "getInt".equals(name) ? (Object) (int) number : (Object) number;
        default:
          return null;
      }
    });
  }

  private interface Handler {
    Object call(String name, Object[] args);
  }

  private static <T> T proxy(Class<T> type, Handler handler) {
    return type.cast(Proxy.newProxyInstance(
        type.getClassLoader(),
        new Class<?>[] {type},
        (self, method, args) -> handler.call(method.getName(), args)));
  }
}
