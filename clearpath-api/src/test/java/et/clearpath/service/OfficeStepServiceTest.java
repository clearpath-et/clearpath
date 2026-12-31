package et.clearpath.service;

import com.google.gson.Gson;
import et.clearpath.dao.OfficeStepDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Department;
import et.clearpath.model.Office;
import et.clearpath.model.OfficeStepItem;
import et.clearpath.model.StepDecisionRequest;
import et.clearpath.model.StepDecisionResult;
import et.clearpath.model.StepReviewer;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OfficeStepServiceTest {

  private static final Gson GSON = new Gson();
  private static final CurrentUser LIBRARY_STAFF =
      new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null,
          new Office(1L, "Library", "LIBRARY"));
  private static final CurrentUser DORM_STAFF =
      new CurrentUser(3L, "Marta Desta", "OFFICE_STAFF", null,
          new Office(2L, "Dormitory", "DORMITORY"));
  private static final CurrentUser CS_HEAD =
      new CurrentUser(5L, "Rahel Girma", "DEPARTMENT_HEAD",
          new Department(1L, "Computer Science", "CS"),
          new Office(4L, "Department", "DEPARTMENT"));
  private static final CurrentUser IS_HEAD =
      new CurrentUser(15L, "IS Head", "DEPARTMENT_HEAD",
          new Department(2L, "Information Systems", "IS"),
          new Office(4L, "Department", "DEPARTMENT"));
  private static final CurrentUser STUDENT =
      new CurrentUser(7L, "Selam Tesfaye", "STUDENT",
          new Department(1L, "Computer Science", "CS"), null);

  @Test
  void officeStaffListsOnlyTheirOwnOfficeSteps() {
    FakeStore store = new FakeStore(libraryStep("PENDING", "IN_PROGRESS"));
    OfficeStepService service = new OfficeStepService(token -> LIBRARY_STAFF, store);

    List<OfficeStepItem> items = service.list("staff-token", null);

    assertEquals(1, items.size());
    assertEquals(1L, store.listedOfficeId);
    assertEquals("PENDING", store.listedStatus);
  }

  @Test
  void departmentHeadListsOnlyTheirDepartmentSteps() {
    FakeStore store = new FakeStore(departmentStep("PENDING", "IN_PROGRESS", 1L));
    OfficeStepService service = new OfficeStepService(token -> CS_HEAD, store);

    service.list("head-token", "all");

    assertEquals(1L, store.listedDepartmentId);
    assertEquals("ALL", store.listedStatus);
  }

  @Test
  void approveSetsStatusReviewerAndOptionalComment() {
    FakeStore store = new FakeStore(libraryStep("PENDING", "IN_PROGRESS"));
    OfficeStepService service = new OfficeStepService(token -> LIBRARY_STAFF, store);

    StepDecisionResult result = service.approve("staff-token", "10", body("{\"comment\":\"Cleared\"}"));

    assertEquals("APPROVED", result.getStep().getStatus());
    assertEquals("Cleared", result.getStep().getComment());
    assertEquals(2L, result.getStep().getReviewer().getId());
    assertEquals("2026-12-25T10:30:00", result.getStep().getDecidedAt());
    assertEquals(1, store.decideCalls);
  }

  @Test
  void approveWithoutBodyStillSucceeds() {
    FakeStore store = new FakeStore(libraryStep("PENDING", "IN_PROGRESS"));
    OfficeStepService service = new OfficeStepService(token -> LIBRARY_STAFF, store);

    StepDecisionResult result = service.approve("staff-token", "10", null);

    assertEquals("APPROVED", result.getStep().getStatus());
    assertNull(result.getStep().getComment());
  }

  @Test
  void rejectWithoutReasonReturns400AndDoesNotChangeStep() {
    FakeStore store = new FakeStore(libraryStep("PENDING", "IN_PROGRESS"));
    OfficeStepService service = new OfficeStepService(token -> LIBRARY_STAFF, store);

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.reject("staff-token", "10", body("{\"reason\":\"   \"}")));

    assertEquals(400, error.getStatus());
    assertEquals(OfficeStepValidator.REASON_REQUIRED, error.getMessage());
    assertEquals(0, store.decideCalls);
    assertEquals("PENDING", store.stored.stepStatus());
  }

  @Test
  void rejectWithReasonSavesDecisionAndComment() {
    FakeStore store = new FakeStore(libraryStep("PENDING", "IN_PROGRESS"));
    OfficeStepService service = new OfficeStepService(token -> LIBRARY_STAFF, store);

    StepDecisionResult result = service.reject(
        "staff-token", "10", body("{\"reason\":\"Unreturned book\"}"));

    assertEquals("REJECTED", result.getStep().getStatus());
    assertEquals("Unreturned book", result.getStep().getComment());
    assertEquals(2L, result.getStep().getReviewer().getId());
    assertEquals(1, store.decideCalls);
  }

  @Test
  void rejectStillSavesWhenTheDecisionEmailFails() {
    FakeStore store = new FakeStore(libraryStep("PENDING", "IN_PROGRESS"));
    StudentDecisionMail failingMail = new StudentDecisionMail(
        requestId -> new et.clearpath.dao.StudentMailDao.StudentContact(
            "selam@aau.edu.et", "Selam Tesfaye"),
        (to, subject, text) -> {
          throw new IllegalStateException("SMTP is down.");
        },
        et.clearpath.config.MailSettings.parse(
            "smtp.example.com", "587", null, null, null, "true", "false", "http://localhost:3000"));
    OfficeStepService service = new OfficeStepService(token -> LIBRARY_STAFF, store, failingMail);

    StepDecisionResult result = service.reject(
        "staff-token", "10", body("{\"reason\":\"Unreturned book\"}"));

    assertEquals("REJECTED", result.getStep().getStatus());
    assertEquals("Unreturned book", result.getStep().getComment());
    assertEquals(1, store.decideCalls);
  }

  @Test
  void libraryStaffGets403OnDormitoryStepAndCanStillApproveLibraryStep() {
    FakeStore dormStore = new FakeStore(dormitoryStep(20L, "PENDING", "IN_PROGRESS"));
    OfficeStepService service = new OfficeStepService(token -> LIBRARY_STAFF, dormStore);

    ApiException approveError = assertThrows(
        ApiException.class,
        () -> service.approve("library-token", "20", null));
    ApiException rejectError = assertThrows(
        ApiException.class,
        () -> service.reject("library-token", "20", body("{\"reason\":\"Not my office\"}")));

    assertEquals(403, approveError.getStatus());
    assertEquals(403, rejectError.getStatus());
    assertEquals(0, dormStore.decideCalls);
    assertEquals("PENDING", dormStore.stored.stepStatus());

    FakeStore libraryStore = new FakeStore(libraryStep("PENDING", "IN_PROGRESS"));
    StepDecisionResult approved = new OfficeStepService(token -> LIBRARY_STAFF, libraryStore)
        .approve("library-token", "10", body("{\"comment\":\"Cleared\"}"));

    assertEquals("APPROVED", approved.getStep().getStatus());
    assertEquals(1, libraryStore.decideCalls);
  }

  @Test
  void blocksCrossOfficeAndCrossDepartmentDecisions() {
    FakeStore libStore = new FakeStore(libraryStep("PENDING", "IN_PROGRESS"));
    ApiException wrongOffice = assertThrows(
        ApiException.class,
        () -> new OfficeStepService(token -> DORM_STAFF, libStore)
            .approve("dorm-token", "10", null));
    assertEquals(403, wrongOffice.getStatus());
    assertEquals(0, libStore.decideCalls);

    ApiException headOnLibrary = assertThrows(
        ApiException.class,
        () -> new OfficeStepService(token -> CS_HEAD, libStore)
            .approve("cs-head-token", "10", null));
    assertEquals(403, headOnLibrary.getStatus());
    assertEquals(0, libStore.decideCalls);

    FakeStore deptStore = new FakeStore(departmentStep("PENDING", "IN_PROGRESS", 1L));
    ApiException wrongDept = assertThrows(
        ApiException.class,
        () -> new OfficeStepService(token -> IS_HEAD, deptStore)
            .reject("is-head-token", "10", body("{\"reason\":\"Missing lab form\"}")));
    assertEquals(403, wrongDept.getStatus());
    assertEquals(0, deptStore.decideCalls);
  }

  @Test
  void returns403BeforeConflictOnAlreadyDecidedOtherOfficeStep() {
    FakeStore decidedDorm = new FakeStore(dormitoryStep(20L, "APPROVED", "COMPLETED"));
    ApiException error = assertThrows(
        ApiException.class,
        () -> new OfficeStepService(token -> LIBRARY_STAFF, decidedDorm)
            .approve("library-token", "20", null));

    assertEquals(403, error.getStatus());
    assertEquals(0, decidedDorm.decideCalls);
    assertEquals("APPROVED", decidedDorm.stored.stepStatus());
  }

  @Test
  void ownershipChangeBeforeTransactionLockStillReturns403WithoutUpdatingRow() {
    FakeStore store = new FakeStore(libraryStep("PENDING", "IN_PROGRESS"));
    store.overrideOnLock = dormitoryStep(10L, "PENDING", "IN_PROGRESS");

    ApiException error = assertThrows(
        ApiException.class,
        () -> new OfficeStepService(token -> LIBRARY_STAFF, store)
            .approve("library-token", "10", null));

    assertEquals(403, error.getStatus());
    assertEquals(0, store.decideCalls);
    assertEquals("PENDING", store.stored.stepStatus());
  }

  @Test
  void blocksDecidedStepInactiveRequestAndBadRole() {
    FakeStore decided = new FakeStore(libraryStep("APPROVED", "IN_PROGRESS"));
    ApiException alreadyDecided = assertThrows(
        ApiException.class,
        () -> new OfficeStepService(token -> LIBRARY_STAFF, decided)
            .approve("staff-token", "10", null));
    assertEquals(409, alreadyDecided.getStatus());

    FakeStore completed = new FakeStore(libraryStep("PENDING", "COMPLETED"));
    ApiException inactive = assertThrows(
        ApiException.class,
        () -> new OfficeStepService(token -> LIBRARY_STAFF, completed)
            .approve("staff-token", "10", null));
    assertEquals(409, inactive.getStatus());

    ApiException student = assertThrows(
        ApiException.class,
        () -> new OfficeStepService(token -> STUDENT, new FakeStore(libraryStep("PENDING", "IN_PROGRESS")))
            .list("student-token", "PENDING"));
    assertEquals(403, student.getStatus());

    ApiException missing = assertThrows(
        ApiException.class,
        () -> new OfficeStepService(token -> LIBRARY_STAFF, new FakeStore(null))
            .approve("staff-token", "99", null));
    assertEquals(404, missing.getStatus());

    ApiException badId = assertThrows(
        ApiException.class,
        () -> new OfficeStepService(token -> LIBRARY_STAFF, new FakeStore(null))
            .approve("staff-token", "abc", null));
    assertEquals(400, badId.getStatus());
  }

  private static OfficeStepDao.StoredStep libraryStep(String stepStatus, String requestStatus) {
    return new OfficeStepDao.StoredStep(10L, 1L, 1L, "LIBRARY", stepStatus, requestStatus, 1L);
  }

  private static OfficeStepDao.StoredStep dormitoryStep(
      long stepId, String stepStatus, String requestStatus) {
    return new OfficeStepDao.StoredStep(stepId, 1L, 2L, "DORMITORY", stepStatus, requestStatus, 1L);
  }

  private static OfficeStepDao.StoredStep departmentStep(
      String stepStatus, String requestStatus, long departmentId) {
    return new OfficeStepDao.StoredStep(
        10L, 1L, 4L, "DEPARTMENT", stepStatus, requestStatus, departmentId);
  }

  private static StepDecisionRequest body(String json) {
    return GSON.fromJson(json, StepDecisionRequest.class);
  }

  private static final class FakeStore implements OfficeStepService.StepStore {
    private OfficeStepDao.StoredStep stored;
    private OfficeStepDao.StoredStep overrideOnLock;
    private long listedOfficeId = -1L;
    private long listedDepartmentId = -1L;
    private String listedStatus;
    private int decideCalls;

    private FakeStore(OfficeStepDao.StoredStep stored) {
      this.stored = stored;
    }

    @Override
    public List<OfficeStepItem> findForOffice(long officeId, String status) throws SQLException {
      this.listedOfficeId = officeId;
      this.listedStatus = status;
      return List.of(sampleItem());
    }

    @Override
    public List<OfficeStepItem> findForDepartment(long departmentId, String status)
        throws SQLException {
      this.listedDepartmentId = departmentId;
      this.listedStatus = status;
      return List.of(sampleItem());
    }

    @Override
    public OfficeStepDao.StoredStep findForDecision(long stepId) {
      return stored != null && stored.id() == stepId ? stored : null;
    }

    @Override
    public StepDecisionResult decide(
        long stepId,
        long reviewerId,
        String decisionStatus,
        String comment,
        OfficeStepDao.OwnershipCheck ownershipCheck) throws SQLException {
      OfficeStepDao.StoredStep locked = overrideOnLock != null ? overrideOnLock : stored;
      if (locked == null) {
        throw new OfficeStepDao.StepNotFoundException();
      }
      if (ownershipCheck == null || !ownershipCheck.allows(locked)) {
        throw new OfficeStepDao.StepForbiddenException();
      }
      decideCalls++;
      stored = new OfficeStepDao.StoredStep(
          stored.id(),
          stored.requestId(),
          stored.officeId(),
          stored.officeType(),
          decisionStatus,
          stored.requestStatus(),
          stored.studentDepartmentId());
      ClearanceStep updated = new ClearanceStep(
          stepId,
          stored.officeId(),
          "Library",
          stored.officeType(),
          decisionStatus,
          comment,
          new StepReviewer(reviewerId, "Yonas Alemu"),
          "2026-12-25T10:30:00");
      return new StepDecisionResult(stored.requestId(), stored.requestStatus(), updated);
    }

    private static OfficeStepItem sampleItem() {
      return new OfficeStepItem(
          10L, 1L, "Selam Tesfaye", "UGR/1001/16", "Computer Science",
          "graduation", "2026", "IN_PROGRESS", "2026-12-25T09:00:00",
          1L, "Library", "LIBRARY", "PENDING", null, null, null);
    }
  }
}
