package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.OfficePending;
import et.clearpath.model.ReportSummary;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReportServiceTest {

  private static final CurrentUser ADMIN =
      new CurrentUser(1L, "Hanna Bekele", "ADMIN", null, null);
  private static final CurrentUser REGISTRAR =
      new CurrentUser(6L, "Samuel Abebe", "REGISTRAR", null, null);
  private static final CurrentUser STUDENT =
      new CurrentUser(7L, "Selam Tesfaye", "STUDENT", null, null);
  private static final CurrentUser LIBRARY_STAFF =
      new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null, null);
  private static final CurrentUser DEPARTMENT_HEAD =
      new CurrentUser(5L, "Rahel Girma", "DEPARTMENT_HEAD", null, null);

  private static final ReportSummary SAMPLE = new ReportSummary(
      10,
      5,
      2,
      3,
      List.of(
          new OfficePending(1L, "Library", 3),
          new OfficePending(2L, "Dormitory", 2),
          new OfficePending(3L, "Cafeteria", 0),
          new OfficePending(4L, "Department", 1),
          new OfficePending(5L, "Registrar", 0)));

  @Test
  void adminReceivesReportSummary() {
    ReportService service = new ReportService(token -> ADMIN, () -> SAMPLE);

    ReportSummary result = service.summary("admin-token");

    assertEquals(10, result.getTotal());
    assertEquals(5, result.getPending());
    assertEquals(2, result.getRejected());
    assertEquals(3, result.getCompleted());
    assertEquals(5, result.getOffices().size());
    assertEquals("Library", result.getOffices().get(0).getName());
    assertEquals(3, result.getOffices().get(0).getPending());
  }

  @Test
  void registrarReceivesReportSummary() {
    ReportService service = new ReportService(token -> REGISTRAR, () -> SAMPLE);

    ReportSummary result = service.summary("registrar-token");

    assertEquals(10, result.getTotal());
    assertEquals(5, result.getPending());
    assertEquals(2, result.getRejected());
    assertEquals(3, result.getCompleted());
  }

  @Test
  void rejectsStudentOfficeStaffAndDepartmentHeadWith403() {
    for (CurrentUser user : List.of(STUDENT, LIBRARY_STAFF, DEPARTMENT_HEAD)) {
      ReportService service = new ReportService(token -> user, () -> {
        throw new AssertionError("Store must not be called for forbidden roles");
      });

      ApiException error = assertThrows(ApiException.class, () -> service.summary("token"));
      assertEquals(403, error.getStatus());
    }
  }

  @Test
  void rejectsMissingSessionWith401() {
    ReportService service = new ReportService(token -> null, () -> SAMPLE);

    ApiException error = assertThrows(ApiException.class, () -> service.summary(null));

    assertEquals(401, error.getStatus());
  }

  @Test
  void mapsDatabaseFailureTo500() {
    ReportService service = new ReportService(token -> ADMIN, () -> {
      throw new SQLException("boom");
    });

    ApiException error = assertThrows(ApiException.class, () -> service.summary("admin-token"));

    assertEquals(500, error.getStatus());
    assertEquals(ReportService.LOAD_ERROR, error.getMessage());
  }

  @Test
  void mapsMissingSummaryTo500() {
    ReportService service = new ReportService(token -> ADMIN, () -> null);

    ApiException error = assertThrows(ApiException.class, () -> service.summary("admin-token"));

    assertEquals(500, error.getStatus());
    assertEquals(ReportService.LOAD_ERROR, error.getMessage());
  }

  @Test
  void keepsOfficeCountsReadOnly() {
    List<OfficePending> offices = new ArrayList<>(List.of(new OfficePending(1L, "Library", 2)));
    ReportSummary summary = new ReportSummary(2, 2, 0, 0, offices);

    offices.clear();

    assertEquals(1, summary.getOffices().size());
    assertThrows(UnsupportedOperationException.class, () -> summary.getOffices().clear());
    assertEquals(List.of(), new ReportSummary(0, 0, 0, 0, null).getOffices());
  }
}
