package et.clearpath.service;

import com.google.gson.Gson;
import et.clearpath.dao.ClearanceRequestDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ClearanceRequest;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Department;
import et.clearpath.model.Office;
import et.clearpath.model.SubmitRequest;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClearanceRequestServiceTest {

  private static final Gson GSON = new Gson();
  private static final CurrentUser STUDENT =
      new CurrentUser(7L, "Selam Tesfaye", "STUDENT", new Department(1L, "Computer Science", "CS"), null);
  private static final CurrentUser OTHER_STUDENT =
      new CurrentUser(8L, "Abel Kebede", "STUDENT", new Department(1L, "Computer Science", "CS"), null);
  private static final CurrentUser STAFF =
      new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null, new Office(1L, "Library", "LIBRARY"));
  private static final CurrentUser HEAD =
      new CurrentUser(5L, "Rahel Girma", "DEPARTMENT_HEAD", new Department(1L, "Computer Science", "CS"),
          new Office(4L, "Department", "DEPARTMENT"));
  private static final CurrentUser OTHER_HEAD =
      new CurrentUser(15L, "Other Head", "DEPARTMENT_HEAD", new Department(2L, "Information Systems", "IS"),
          new Office(4L, "Department", "DEPARTMENT"));
  private static final CurrentUser REGISTRAR =
      new CurrentUser(6L, "Samuel Abebe", "REGISTRAR", null, new Office(5L, "Registrar", "REGISTRAR"));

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
      assertNull(step.getReviewer());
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

  @Test
  void ownerSeesTheirRequestAndFourSteps() {
    FakeStore store = storeWithStudentRequest();
    ClearanceRequestService service = new ClearanceRequestService(token -> STUDENT, store);

    ClearanceRequest found = service.findVisible("student-token", "1");
    List<ClearanceRequest> mine = service.mine("student-token");

    assertEquals(1L, found.getId());
    assertEquals(4, found.getSteps().size());
    assertEquals("Library", found.getSteps().get(0).getOfficeName());
    assertEquals(1, mine.size());
    assertEquals(1L, mine.get(0).getId());
  }

  @Test
  void anotherStudentGetsNotFound() {
    FakeStore store = storeWithStudentRequest();
    ClearanceRequestService service = new ClearanceRequestService(token -> OTHER_STUDENT, store);

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.findVisible("other-token", "1"));

    assertEquals(404, error.getStatus());
    assertEquals(ClearanceRequestService.NOT_FOUND, error.getMessage());
    assertTrue(service.mine("other-token").isEmpty());
  }

  @Test
  void libraryStaffCanOpenARequestThatTouchesTheirOffice() {
    FakeStore store = storeWithStudentRequest();
    ClearanceRequestService service = new ClearanceRequestService(token -> STAFF, store);

    ClearanceRequest found = service.findVisible("staff-token", "1");

    assertEquals(1L, found.getId());
    assertEquals(4, found.getSteps().size());
  }

  @Test
  void departmentHeadSeesOnlyTheirDepartment() {
    FakeStore store = storeWithStudentRequest();
    ClearanceRequestService allowed = new ClearanceRequestService(token -> HEAD, store);
    ClearanceRequestService blocked = new ClearanceRequestService(token -> OTHER_HEAD, store);

    assertEquals(1L, allowed.findVisible("head-token", "1").getId());

    ApiException error = assertThrows(
        ApiException.class,
        () -> blocked.findVisible("other-head-token", "1"));
    assertEquals(403, error.getStatus());
    assertEquals(ClearanceRequestService.FORBIDDEN, error.getMessage());
  }

  @Test
  void registrarCanOpenAnyRequest() {
    FakeStore store = storeWithStudentRequest();
    ClearanceRequestService service = new ClearanceRequestService(token -> REGISTRAR, store);

    assertEquals(1L, service.findVisible("registrar-token", "1").getId());
  }

  @Test
  void missingRequestIsNotFound() {
    ClearanceRequestService service = new ClearanceRequestService(token -> STUDENT, new FakeStore());

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.findVisible("student-token", "99"));

    assertEquals(404, error.getStatus());
  }

  @Test
  void badRequestIdIsRejected() {
    ClearanceRequestService service = new ClearanceRequestService(token -> STUDENT, new FakeStore());

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.findVisible("student-token", "abc"));

    assertEquals(400, error.getStatus());
    assertEquals(ClearanceRequestService.BAD_ID, error.getMessage());
  }

  private static FakeStore storeWithStudentRequest() {
    FakeStore store = new FakeStore();
    new ClearanceRequestService(token -> STUDENT, store).submit("student-token", body("graduation", "2026"));
    return store;
  }

  private static SubmitRequest body(String type, String academicYear) {
    return GSON.fromJson(
        "{\"type\":\"" + type + "\",\"academicYear\":\"" + academicYear + "\"}",
        SubmitRequest.class);
  }

  private static final class FakeStore implements ClearanceRequestService.RequestStore {
    private final List<Saved> savedRequests = new ArrayList<>();
    private final AtomicInteger savedSteps = new AtomicInteger();
    private boolean failOnInsert;
    private boolean failWithDuplicate;

    @Override
    public boolean hasActiveRequest(long studentId, String academicYear) {
      return savedRequests.stream().anyMatch(saved ->
          saved.studentId == studentId && academicYear.equals(saved.request.getAcademicYear()));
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
      savedRequests.add(new Saved(studentId, 1L, created));
      savedSteps.addAndGet(steps.size());
      return created;
    }

    @Override
    public List<ClearanceRequest> findByStudent(long studentId) {
      List<ClearanceRequest> found = new ArrayList<>();
      for (int i = savedRequests.size() - 1; i >= 0; i--) {
        Saved saved = savedRequests.get(i);
        if (saved.studentId == studentId) {
          found.add(saved.request);
        }
      }
      return found;
    }

    @Override
    public ClearanceRequestDao.StoredRequest findById(long requestId) {
      return savedRequests.stream()
          .filter(saved -> saved.request.getId() == requestId)
          .findFirst()
          .map(saved -> new ClearanceRequestDao.StoredRequest(
              saved.studentId, saved.departmentId, saved.request))
          .orElse(null);
    }

    @Override
    public boolean requestHasOffice(long requestId, long officeId) {
      ClearanceRequestDao.StoredRequest stored = findById(requestId);
      if (stored == null) {
        return false;
      }
      return stored.request().getSteps().stream().anyMatch(step -> step.getOfficeId() == officeId);
    }

    private static ClearanceStep step(long id, long officeId, String name, String type) {
      return new ClearanceStep(id, officeId, name, type, "PENDING", null, null, null);
    }

    private record Saved(long studentId, Long departmentId, ClearanceRequest request) {
    }
  }
}
