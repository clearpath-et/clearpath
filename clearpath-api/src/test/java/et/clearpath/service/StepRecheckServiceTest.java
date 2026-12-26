package et.clearpath.service;

import et.clearpath.dao.StepRecheckDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.StepDecisionResult;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StepRecheckServiceTest {

  private static final CurrentUser OWNER =
      new CurrentUser(7L, "Selam Tesfaye", "STUDENT", null, null);
  private static final CurrentUser OTHER_STUDENT =
      new CurrentUser(8L, "Abel Kebede", "STUDENT", null, null);
  private static final CurrentUser LIBRARY_STAFF =
      new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null, null);
  private static final CurrentUser DEPARTMENT_HEAD =
      new CurrentUser(5L, "Rahel Girma", "DEPARTMENT_HEAD", null, null);
  private static final CurrentUser REGISTRAR =
      new CurrentUser(6L, "Samuel Abebe", "REGISTRAR", null, null);
  private static final CurrentUser ADMIN =
      new CurrentUser(1L, "Hanna Bekele", "ADMIN", null, null);

  @Test
  void rejectedLibraryStepReturnsToPendingForOwner() {
    FakeStore store = new FakeStore(10L, 7L, "REJECTED", "IN_PROGRESS");
    StepRecheckService service = new StepRecheckService(token -> OWNER, store);

    StepDecisionResult result = service.requestRecheck("owner-token", "10");

    assertEquals(1L, result.getRequestId());
    assertEquals("IN_PROGRESS", result.getRequestStatus());
    assertEquals("PENDING", result.getStep().getStatus());
    assertNull(result.getStep().getComment());
    assertNull(result.getStep().getReviewer());
    assertNull(result.getStep().getDecidedAt());
    assertEquals(1, store.resetCalls);
    assertEquals(1, store.auditCalls);
  }

  @Test
  void approvedAndPendingStepsCannotBeRechecked() {
    FakeStore approved = new FakeStore(10L, 7L, "APPROVED", "IN_PROGRESS");
    ApiException approvedError = assertThrows(
        ApiException.class,
        () -> new StepRecheckService(token -> OWNER, approved).requestRecheck("owner-token", "10"));
    assertEquals(409, approvedError.getStatus());
    assertEquals(0, approved.resetCalls);
    assertEquals("APPROVED", approved.status);

    FakeStore pending = new FakeStore(10L, 7L, "PENDING", "IN_PROGRESS");
    ApiException pendingError = assertThrows(
        ApiException.class,
        () -> new StepRecheckService(token -> OWNER, pending).requestRecheck("owner-token", "10"));
    assertEquals(409, pendingError.getStatus());
    assertEquals(0, pending.resetCalls);
    assertEquals("PENDING", pending.status);
  }

  @Test
  void anotherStudentGets403AndDoesNotChangeStep() {
    FakeStore store = new FakeStore(10L, 7L, "REJECTED", "IN_PROGRESS");
    StepRecheckService service = new StepRecheckService(token -> OTHER_STUDENT, store);

    ApiException error = assertThrows(
        ApiException.class, () -> service.requestRecheck("other-token", "10"));

    assertEquals(403, error.getStatus());
    assertEquals(0, store.resetCalls);
    assertEquals(0, store.auditCalls);
    assertEquals("REJECTED", store.status);
  }

  @Test
  void nonStudentRolesGet403() {
    for (CurrentUser user : List.of(LIBRARY_STAFF, DEPARTMENT_HEAD, REGISTRAR, ADMIN)) {
      FakeStore store = new FakeStore(10L, 7L, "REJECTED", "IN_PROGRESS");
      ApiException error = assertThrows(
          ApiException.class,
          () -> new StepRecheckService(token -> user, store).requestRecheck("token", "10"));
      assertEquals(403, error.getStatus());
      assertEquals(0, store.resetCalls);
    }
  }

  @Test
  void handlesInactiveRequestMissingSessionMissingStepAndBadId() {
    FakeStore completed = new FakeStore(10L, 7L, "REJECTED", "COMPLETED");
    assertEquals(409, assertThrows(
        ApiException.class,
        () -> new StepRecheckService(token -> OWNER, completed).requestRecheck("token", "10"))
        .getStatus());

    assertEquals(401, assertThrows(
        ApiException.class,
        () -> new StepRecheckService(token -> null, completed).requestRecheck(null, "10"))
        .getStatus());

    assertEquals(404, assertThrows(
        ApiException.class,
        () -> new StepRecheckService(token -> OWNER, completed).requestRecheck("token", "99"))
        .getStatus());

    assertEquals(400, assertThrows(
        ApiException.class,
        () -> new StepRecheckService(token -> OWNER, completed).requestRecheck("token", "abc"))
        .getStatus());
  }

  private static final class FakeStore implements StepRecheckService.RecheckStore {
    private final long stepId;
    private final long ownerId;
    private final String requestStatus;
    private String status;
    private int resetCalls;
    private int auditCalls;

    private FakeStore(long stepId, long ownerId, String status, String requestStatus) {
      this.stepId = stepId;
      this.ownerId = ownerId;
      this.status = status;
      this.requestStatus = requestStatus;
    }

    @Override
    public StepDecisionResult requestRecheck(long id, long studentId) throws SQLException {
      if (id != stepId) {
        throw new StepRecheckDao.StepNotFoundException();
      }
      if (studentId != ownerId) {
        throw new StepRecheckDao.StepForbiddenException();
      }
      if (!"IN_PROGRESS".equals(requestStatus)
          && !"SUBMITTED".equals(requestStatus)
          && !"READY_FOR_REGISTRAR".equals(requestStatus)) {
        throw new StepRecheckDao.StepConflictException("This clearance request is no longer active.");
      }
      if (!"REJECTED".equals(status)) {
        throw new StepRecheckDao.StepConflictException(
            "Only a rejected step can be sent for a re-check.");
      }
      status = "PENDING";
      resetCalls++;
      auditCalls++;
      ClearanceStep updated = new ClearanceStep(
          id, 1L, "Library", "LIBRARY", "PENDING", null, null, null);
      return new StepDecisionResult(1L, requestStatus, updated);
    }
  }
}
