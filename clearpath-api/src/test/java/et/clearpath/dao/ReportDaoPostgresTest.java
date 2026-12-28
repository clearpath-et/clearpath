package et.clearpath.dao;

import et.clearpath.model.OfficePending;
import et.clearpath.model.ReportSummary;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Runs the report query on a real Postgres loaded with {@code db/schema.sql} and
 * {@code db/seed.sql}. Set {@code CLEARPATH_TEST_DB_URL} to a JDBC URL to enable it.
 * Each test works in its own throwaway schema.
 */
@EnabledIfEnvironmentVariable(named = "CLEARPATH_TEST_DB_URL", matches = "jdbc:postgresql:.+")
class ReportDaoPostgresTest {

  private static final List<String> STEP_OFFICES =
      List.of("Library", "Dormitory", "Cafeteria", "Department");

  private final ReportDao dao = new ReportDao();
  private Connection connection;
  private String schema;

  @BeforeEach
  void loadSchemaAndSeed() throws Exception {
    connection = DriverManager.getConnection(
        System.getenv("CLEARPATH_TEST_DB_URL"),
        System.getenv().getOrDefault("CLEARPATH_TEST_DB_USER", "postgres"),
        System.getenv().getOrDefault("CLEARPATH_TEST_DB_PASSWORD", ""));
    schema = "report_test_" + UUID.randomUUID().toString().replace("-", "");
    execute("CREATE SCHEMA " + schema);
    execute("SET search_path TO " + schema);
    execute(readDbFile("schema.sql"));
    execute(readDbFile("seed.sql"));
  }

  @AfterEach
  void dropSchema() throws SQLException {
    if (connection != null) {
      try {
        execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
      } finally {
        connection.close();
      }
    }
  }

  @Test
  void seedOnlyDatabaseReportsZeroForEveryOffice() throws Exception {
    ReportSummary summary = dao.summary(connection);

    assertTotals(summary, 0, 0, 0, 0);
    assertEquals(
        List.of("Library", "Dormitory", "Cafeteria", "Department", "Registrar"),
        summary.getOffices().stream().map(OfficePending::getName).toList());
    summary.getOffices().forEach(office -> assertEquals(0, office.getPending()));
    assertMatchesDirectSql(summary);
  }

  @Test
  void demoRequestsMatchDirectSqlCounts() throws Exception {
    // Waiting everywhere.
    addRequest(1, "IN_PROGRESS", Map.of());
    // Library approved, the rest still waiting.
    addRequest(2, "SUBMITTED", Map.of("Library", "APPROVED"));
    // Two rejected steps still count as one rejected request.
    addRequest(3, "IN_PROGRESS", Map.of("Library", "REJECTED", "Dormitory", "REJECTED"));
    // Waiting for the registrar.
    addRequest(4, "READY_FOR_REGISTRAR", allApproved());
    addRequest(5, "COMPLETED", allApproved());
    // Cancelled counts only in the total, and its leftover steps are ignored.
    addRequest(6, "CANCELLED", Map.of("Library", "REJECTED"));
    // Drafts are left out entirely.
    addRequest(7, "DRAFT", Map.of());

    ReportSummary summary = dao.summary(connection);

    assertTotals(summary, 6, 3, 1, 1);
    assertEquals(
        List.of(1, 2, 3, 3, 1),
        summary.getOffices().stream().map(OfficePending::getPending).toList());
    assertMatchesDirectSql(summary);
  }

  @Test
  void totalsStillLoadWhenNoOfficesExist() throws Exception {
    execute("DELETE FROM users");
    execute("DELETE FROM offices");

    ReportSummary summary = dao.summary(connection);

    assertTotals(summary, 0, 0, 0, 0);
    assertEquals(List.of(), summary.getOffices());
  }

  private void assertMatchesDirectSql(ReportSummary summary) throws Exception {
    List<String> checks = Arrays.stream(readDbFile("report-check.sql").split(";"))
        .map(String::trim)
        .filter(sql -> !sql.isEmpty())
        .toList();
    assertEquals(5, checks.size());

    assertEquals(count(checks.get(0)), summary.getTotal());
    assertEquals(count(checks.get(1)), summary.getPending());
    assertEquals(count(checks.get(2)), summary.getRejected());
    assertEquals(count(checks.get(3)), summary.getCompleted());

    List<String> expected = new ArrayList<>();
    try (Statement statement = connection.createStatement();
         ResultSet rows = statement.executeQuery(checks.get(4))) {
      while (rows.next()) {
        expected.add(rows.getLong("id") + ":" + rows.getString("name") + ":" + rows.getInt("pending"));
      }
    }
    List<String> actual = summary.getOffices().stream()
        .map(office -> office.getId() + ":" + office.getName() + ":" + office.getPending())
        .toList();
    assertEquals(expected, actual);
  }

  private static void assertTotals(
      ReportSummary summary, int total, int pending, int rejected, int completed) {
    assertEquals(total, summary.getTotal(), "total");
    assertEquals(pending, summary.getPending(), "pending");
    assertEquals(rejected, summary.getRejected(), "rejected");
    assertEquals(completed, summary.getCompleted(), "completed");
  }

  private static Map<String, String> allApproved() {
    return Map.of(
        "Library", "APPROVED",
        "Dormitory", "APPROVED",
        "Cafeteria", "APPROVED",
        "Department", "APPROVED");
  }

  private void addRequest(int student, String status, Map<String, String> steps)
      throws SQLException {
    long requestId;
    try (PreparedStatement statement = connection.prepareStatement("""
        INSERT INTO clearance_requests (student_id, type, academic_year, status, submitted_at)
        SELECT id, 'graduation', '2026', ?, NOW() FROM users WHERE university_id = ?
        RETURNING id
        """)) {
      statement.setString(1, status);
      statement.setString(2, "UGR/%d/16".formatted(1000 + student));
      try (ResultSet rows = statement.executeQuery()) {
        rows.next();
        requestId = rows.getLong(1);
      }
    }
    try (PreparedStatement statement = connection.prepareStatement("""
        INSERT INTO clearance_steps (request_id, office_id, status)
        SELECT ?, id, ? FROM offices WHERE name = ?
        """)) {
      for (String office : STEP_OFFICES) {
        statement.setLong(1, requestId);
        statement.setString(2, steps.getOrDefault(office, "PENDING"));
        statement.setString(3, office);
        statement.executeUpdate();
      }
    }
  }

  private int count(String sql) throws SQLException {
    try (Statement statement = connection.createStatement();
         ResultSet rows = statement.executeQuery(sql)) {
      rows.next();
      return rows.getInt(1);
    }
  }

  private void execute(String sql) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }

  private static String readDbFile(String name) throws Exception {
    return Files.readString(Path.of("..", "db", name));
  }
}
