package et.clearpath.dao;

import et.clearpath.model.AuditLogEntry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.function.Executable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Runs real decisions on Postgres and checks that each audit row commits or rolls back
 * with its decision. Set {@code CLEARPATH_TEST_DB_URL} to a JDBC URL to enable it.
 */
@EnabledIfEnvironmentVariable(named = "CLEARPATH_TEST_DB_URL", matches = "jdbc:postgresql:.+")
class AuditLogPostgresTest {

  private static final Map<String, String> REVIEWERS = Map.of(
      "Library", "LIB/0001",
      "Dormitory", "DRM/0001",
      "Cafeteria", "CAF/0001",
      "Department", "DEP/0001");

  private Connection connection;
  private String schema;
  private DecisionTransaction transaction;
  private long studentId;
  private long registrarId;
  private long requestId;

  @BeforeEach
  void setUp() throws Exception {
    connection = open();
    schema = "audit_test_" + UUID.randomUUID().toString().replace("-", "");
    execute("CREATE SCHEMA " + schema);
    execute("SET search_path TO " + schema);
    execute(Files.readString(Path.of("..", "db", "schema.sql")));
    execute(Files.readString(Path.of("..", "db", "seed.sql")));
    transaction = new DecisionTransaction(() -> {
      Connection scoped = open();
      try (Statement statement = scoped.createStatement()) {
        statement.execute("SET search_path TO " + schema);
      }
      return scoped;
    });

    studentId = userId("UGR/1001/16");
    registrarId = userId("REG/0001");
    requestId = number("""
        INSERT INTO clearance_requests (student_id, type, academic_year, status, submitted_at)
        VALUES (?, 'graduation', '2026', 'IN_PROGRESS', NOW())
        RETURNING id
        """, studentId);
    execute("""
        INSERT INTO clearance_steps (request_id, office_id, status)
        SELECT %d, id, 'PENDING' FROM offices WHERE type <> 'REGISTRAR'
        """.formatted(requestId));
  }

  @AfterEach
  void tearDown() throws SQLException {
    if (connection != null) {
      try {
        execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
      } finally {
        connection.close();
      }
    }
  }

  @Test
  void approvingAStepAddsOneAuditRow() throws SQLException {
    long stepId = stepId("Library");
    long reviewerId = userId("LIB/0001");

    decide(new AuditLogDao(), "Library", "APPROVED", "All clear");

    assertEquals(
        List.of(reviewerId + " STEP_APPROVED clearance_step " + stepId),
        auditRows());
    assertEquals(1, number("""
        SELECT COUNT(*) FROM audit_log a
        JOIN clearance_steps s ON s.id = a.entity_id
        WHERE a.created_at = s.decided_at
        """));
  }

  @Test
  void recordsEveryDecisionOnTheFullClearancePath() throws SQLException {
    decide(new AuditLogDao(), "Library", "REJECTED", "Book overdue");
    new StepRecheckDao(new AuditLogDao(), transaction)
        .requestRecheck(stepId("Library"), studentId);
    approveAll();
    new RegistrarDao(new AuditLogDao(), transaction)
        .finalizeRequest(requestId, registrarId, "Done");

    List<String> rows = auditRows();
    long library = stepId("Library");
    assertEquals(7, rows.size());
    assertEquals(userId("LIB/0001") + " STEP_REJECTED clearance_step " + library, rows.get(0));
    assertEquals(studentId + " RECHECK_REQUESTED clearance_step " + library, rows.get(1));
    assertEquals(registrarId + " REQUEST_FINALIZED clearance_request " + requestId, rows.get(6));
  }

  @Test
  void rollsBackTheAuditRowWithEveryFailedDecision() throws SQLException {
    AuditLogDao failing = new FailingAfterInsert();
    long library = stepId("Library");

    assertRollsBack(() -> decide(failing, "Library", "APPROVED", null));
    assertRollsBack(() -> decide(failing, "Library", "REJECTED", "Book overdue"));

    decide(new AuditLogDao(), "Library", "REJECTED", "Book overdue");
    assertRollsBack(() -> new StepRecheckDao(failing, transaction)
        .requestRecheck(library, studentId));

    new StepRecheckDao(new AuditLogDao(), transaction).requestRecheck(library, studentId);
    approveAll();
    assertRollsBack(() -> new RegistrarDao(failing, transaction)
        .finalizeRequest(requestId, registrarId, null));
    assertEquals(0, number("SELECT COUNT(*) FROM certificates"));
  }

  @Test
  void rollsBackTheDecisionWhenTheAuditRowCannotBeSaved() throws SQLException {
    execute("ALTER TABLE audit_log ADD CONSTRAINT block_audit CHECK (false)");

    assertThrows(SQLException.class,
        () -> decide(new AuditLogDao(), "Library", "APPROVED", null));

    assertEquals("PENDING", text("SELECT status FROM clearance_steps WHERE id = " + stepId("Library")));
  }

  @Test
  void writesNothingForARepeatedDecision() throws SQLException {
    decide(new AuditLogDao(), "Library", "APPROVED", null);

    assertThrows(OfficeStepDao.StepConflictException.class,
        () -> decide(new AuditLogDao(), "Library", "APPROVED", null));

    assertEquals(1, auditRows().size());
  }

  private void assertRollsBack(Executable decision) throws SQLException {
    List<String> auditBefore = auditRows();
    String stateBefore = state();

    SQLException failure = assertThrows(SQLException.class, decision);
    assertEquals("Simulated failure after the audit insert.", failure.getMessage());

    assertEquals(auditBefore, auditRows());
    assertEquals(stateBefore, state());
  }

  private void approveAll() throws SQLException {
    for (String office : REVIEWERS.keySet()) {
      decide(new AuditLogDao(), office, "APPROVED", null);
    }
  }

  private void decide(AuditLogDao audit, String office, String status, String comment)
      throws SQLException {
    new OfficeStepDao(audit, transaction)
        .decide(stepId(office), userId(REVIEWERS.get(office)), status, comment, step -> true);
  }

  private String state() throws SQLException {
    return text("""
        SELECT r.status || ':' || string_agg(s.id || '=' || s.status, ',' ORDER BY s.id)
        FROM clearance_requests r
        JOIN clearance_steps s ON s.request_id = r.id
        GROUP BY r.status
        """);
  }

  private List<String> auditRows() throws SQLException {
    List<String> rows = new ArrayList<>();
    try (Statement statement = connection.createStatement();
         ResultSet result = statement.executeQuery("""
             SELECT actor_id || ' ' || action || ' ' || entity_type || ' ' || entity_id
             FROM audit_log ORDER BY id
             """)) {
      while (result.next()) {
        rows.add(result.getString(1));
      }
    }
    return rows;
  }

  private long userId(String universityId) throws SQLException {
    return number("SELECT id FROM users WHERE university_id = ?", universityId);
  }

  private long stepId(String office) throws SQLException {
    return number("""
        SELECT s.id FROM clearance_steps s JOIN offices o ON o.id = s.office_id
        WHERE o.name = ?
        """, office);
  }

  private long number(String sql, Object... params) throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      for (int index = 0; index < params.length; index++) {
        statement.setObject(index + 1, params[index]);
      }
      try (ResultSet rows = statement.executeQuery()) {
        rows.next();
        return rows.getLong(1);
      }
    }
  }

  private String text(String sql) throws SQLException {
    try (Statement statement = connection.createStatement();
         ResultSet rows = statement.executeQuery(sql)) {
      rows.next();
      return rows.getString(1);
    }
  }

  private void execute(String sql) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }

  private static Connection open() throws SQLException {
    return DriverManager.getConnection(
        System.getenv("CLEARPATH_TEST_DB_URL"),
        System.getenv().getOrDefault("CLEARPATH_TEST_DB_USER", "postgres"),
        System.getenv().getOrDefault("CLEARPATH_TEST_DB_PASSWORD", ""));
  }

  /** Writes the audit row, confirms it exists in the transaction, then fails the decision. */
  private static final class FailingAfterInsert extends AuditLogDao {
    @Override
    public void record(Connection connection, AuditLogEntry entry) throws SQLException {
      super.record(connection, entry);
      try (Statement statement = connection.createStatement();
           ResultSet rows = statement.executeQuery(
               "SELECT action FROM audit_log ORDER BY id DESC LIMIT 1")) {
        rows.next();
        assertEquals(entry.action(), rows.getString(1));
      }
      throw new SQLException("Simulated failure after the audit insert.");
    }
  }
}
