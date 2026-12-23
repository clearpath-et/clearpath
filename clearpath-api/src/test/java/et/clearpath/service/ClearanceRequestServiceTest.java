package et.clearpath.service;

import com.google.gson.Gson;
import et.clearpath.dao.ClearanceRequestDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ClearanceRequest;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.SubmitRequest;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClearanceRequestServiceTest {

  private static final Gson GSON = new Gson();
  private static final CurrentUser STUDENT =
      new CurrentUser(7L, "Selam Tesfaye", "STUDENT", null, null);
  private static final CurrentUser STAFF =
      new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null, null);

  @Test
  void studentSubmitCreatesFourPendingSteps() {
    FakeStore store = new FakeStore();
    ClearanceRequestService service = new ClearanceRequestService(token -> STUDENT, store);

    ClearanceRequest created = service.submit("student-token", body("graduation", "2026"));

    assertEquals("graduation", created.getType());
    assertEquals("2026", created.getAcademicYear());
    assertEquals("IN_PROGRESS", created.getStatus());
    assertEquals(4, created.getSteps().size());
    assertEquals("Library", created.getSteps().get(0).getOfficeName());
    assertEquals("Department", created.getSteps().get(3).getOfficeName());
    for (ClearanceStep step : created.getSteps()) {
      assertEquals("PENDING", step.getStatus());
    }
    assertEquals(1, store.savedRequests.size());
  }

  @Test
  void secondSubmitInTheSameYearAddsNoRows() {
    FakeStore store = new FakeStore();
    ClearanceRequestService service = new ClearanceRequestService(token -> STUDENT, store);
    service.submit("student-token", body("graduation", "2026"));

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.submit("student-token", body("withdrawal", "2026")));

    assertEquals(409, error.getStatus());
    assertEquals(ClearanceRequestService.DUPLICATE, error.getMessage());
    assertEquals(1, store.savedRequests.size());
    assertEquals(4, store.savedSteps.get());
  }

  @Test
  void uniqueKeyRaceStillReturnsTheClearError() {
    FakeStore store = new FakeStore();
    store.failWithDuplicate = true;
    ClearanceRequestService service = new ClearanceRequestService(token -> STUDENT, store);

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.submit("student-token", body("semester-end", "2026")));

    assertEquals(409, error.getStatus());
    assertTrue(store.savedRequests.isEmpty());
  }

  @Test
  void failedInsertLeavesNoSavedRequest() {
    FakeStore store = new FakeStore();
    store.failOnInsert = true;
    ClearanceRequestService service = new ClearanceRequestService(token -> STUDENT, store);

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.submit("student-token", body("graduation", "2026")));

    assertEquals(500, error.getStatus());
    assertTrue(store.savedRequests.isEmpty());
    assertEquals(0, store.savedSteps.get());
  }

  @Test
  void officeStaffGetsForbidden403() {
    ClearanceRequestService service = new ClearanceRequestService(token -> STAFF, new FakeStore());

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.submit("staff-token", body("graduation", "2026")));

    assertEquals(403, error.getStatus());
  }

  @Test
  void missingTokenGetsUnauthorized401() {
    ClearanceRequestService service = new ClearanceRequestService(token -> null, new FakeStore());

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.submit(null, body("graduation", "2026")));

    assertEquals(401, error.getStatus());
  }

  private static SubmitRequest body(String type, String academicYear) {
    return GSON.fromJson(
        "{\"type\":\"" + type + "\",\"academicYear\":\"" + academicYear + "\"}",
        SubmitRequest.class);
  }

  private static final class FakeStore implements ClearanceRequestService.RequestStore {
    private final List<ClearanceRequest> savedRequests = new ArrayList<>();
    private final AtomicInteger savedSteps = new AtomicInteger();
    private boolean failOnInsert;
    private boolean failWithDuplicate;

    @Override
    public boolean hasActiveRequest(long studentId, String academicYear) {
      return savedRequests.stream().anyMatch(request -> academicYear.equals(request.getAcademicYear()));
    }

    @Override
    public ClearanceRequest submit(long studentId, String type, String academicYear)
        throws SQLException {
      if (failWithDuplicate) {
        throw new ClearanceRequestDao.ActiveRequestExistsException();
      }
      if (failOnInsert) {
        throw new SQLException("step insert failed");
      }
      List<ClearanceStep> steps = List.of(
          step(1, 1, "Library", "LIBRARY"),
          step(2, 2, "Dormitory", "DORMITORY"),
          step(3, 3, "Cafeteria", "CAFETERIA"),
          step(4, 4, "Department", "DEPARTMENT"));
      ClearanceRequest created = new ClearanceRequest(
          savedRequests.size() + 1L,
          type,
          academicYear,
          "IN_PROGRESS",
          "2026-12-23T12:00:00",
          steps);
      savedRequests.add(created);
      savedSteps.addAndGet(steps.size());
      return created;
    }

    private static ClearanceStep step(long id, long officeId, String name, String type) {
      return new ClearanceStep(id, officeId, name, type, "PENDING", null, null);
    }
  }
}
