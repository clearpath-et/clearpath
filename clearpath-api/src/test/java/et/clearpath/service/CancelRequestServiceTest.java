package et.clearpath.service;

import et.clearpath.dao.CancelRequestDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ClearanceRequest;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Department;
import et.clearpath.model.Office;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CancelRequestServiceTest {

  private static final CurrentUser STUDENT =
      new CurrentUser(7L, "Selam Tesfaye", "STUDENT", new Department(1L, "Computer Science", "CS"), null);
  private static final CurrentUser STAFF =
      new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null, new Office(1L, "Library", "LIBRARY"));

  @Test
  void ownerCanCancelWhileEveryStepIsPending() {
    FakeStore store = new FakeStore();
    CancelRequestService service = new CancelRequestService(token -> STUDENT, store);

    ClearanceRequest cancelled = service.cancel("student-token", "4");

    assertEquals("CANCELLED", cancelled.getStatus());
    assertEquals(1, store.calls);
  }

  @Test
  void cancelFailsAfterOneApproval() {
    FakeStore store = new FakeStore();
    store.conflict = "You can cancel only while every office step is still pending.";
    CancelRequestService service = new CancelRequestService(token -> STUDENT, store);

    ApiException error = assertThrows(ApiException.class, () -> service.cancel("student-token", "4"));

    assertEquals(409, error.getStatus());
    assertEquals("You can cancel only while every office step is still pending.", error.getMessage());
  }

  @Test
  void anotherStudentGetsNotFound() {
    FakeStore store = new FakeStore();
    store.missing = true;
    CancelRequestService service = new CancelRequestService(token -> STUDENT, store);

    ApiException error = assertThrows(ApiException.class, () -> service.cancel("student-token", "4"));

    assertEquals(404, error.getStatus());
  }

  @Test
  void staffCannotCancel() {
    FakeStore store = new FakeStore();
    CancelRequestService service = new CancelRequestService(token -> STAFF, store);

    ApiException error = assertThrows(ApiException.class, () -> service.cancel("staff-token", "4"));

    assertEquals(403, error.getStatus());
    assertEquals(0, store.calls);
  }

  private static final class FakeStore implements CancelRequestService.CancelStore {
    private int calls;
    private boolean missing;
    private String conflict;

    @Override
    public ClearanceRequest cancel(long requestId, long studentId) throws CancelRequestDao.RequestNotFoundException,
        CancelRequestDao.RequestConflictException {
      calls++;
      if (missing) {
        throw new CancelRequestDao.RequestNotFoundException();
      }
      if (conflict != null) {
        throw new CancelRequestDao.RequestConflictException(conflict);
      }
      return new ClearanceRequest(
          requestId,
          "graduation",
          "2026",
          "CANCELLED",
          "2026-12-30T18:00:00",
          List.of(new ClearanceStep(1L, 1L, "Library", "LIBRARY", "PENDING", null, null, null)));
    }
  }
}
