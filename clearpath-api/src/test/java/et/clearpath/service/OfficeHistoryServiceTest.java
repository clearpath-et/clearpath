package et.clearpath.service;

import et.clearpath.dao.OfficeHistoryDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Department;
import et.clearpath.model.Office;
import et.clearpath.model.OfficeDecision;
import et.clearpath.model.OfficeHistory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfficeHistoryServiceTest {

  private static final CurrentUser LIBRARY =
      new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null, new Office(1L, "Library", "LIBRARY"));
  private static final CurrentUser DORM =
      new CurrentUser(3L, "Hanna Bekele", "OFFICE_STAFF", null, new Office(2L, "Dormitory", "DORMITORY"));
  private static final CurrentUser HEAD =
      new CurrentUser(5L, "Rahel Girma", "DEPARTMENT_HEAD", new Department(1L, "Computer Science", "CS"),
          new Office(4L, "Department", "DEPARTMENT"));
  private static final CurrentUser OTHER_HEAD =
      new CurrentUser(15L, "Other Head", "DEPARTMENT_HEAD", new Department(2L, "Information Systems", "IS"),
          new Office(4L, "Department", "DEPARTMENT"));

  @Test
  void libraryStaffSeePastLibraryDecisionsForThatStudent() {
    FakeStore store = new FakeStore();
    OfficeHistoryService service = new OfficeHistoryService(token -> LIBRARY, store);

    OfficeHistory history = service.find("staff-token", "12");

    assertEquals("Selam Tesfaye", history.getStudentName());
    assertEquals("Library", history.getOfficeName());
    assertEquals(1, history.getDecisions().size());
    assertEquals("Unpaid balance", history.getDecisions().get(0).getComment());
    assertEquals(1L, store.lastOfficeId);
  }

  @Test
  void dormitoryStaffCannotReadARequestOutsideTheirOffice() {
    FakeStore store = new FakeStore();
    store.officeIdOnRequest = 1L;
    OfficeHistoryService service = new OfficeHistoryService(token -> DORM, store);

    ApiException error = assertThrows(ApiException.class, () -> service.find("dorm-token", "12"));

    assertEquals(403, error.getStatus());
  }

  @Test
  void departmentHeadCannotReadAnotherDepartment() {
    FakeStore store = new FakeStore();
    store.officeIdOnRequest = 4L;
    OfficeHistoryService service = new OfficeHistoryService(token -> OTHER_HEAD, store);

    ApiException error = assertThrows(ApiException.class, () -> service.find("head-token", "12"));

    assertEquals(403, error.getStatus());
  }

  @Test
  void departmentHeadSeesOwnDepartmentHistory() {
    FakeStore store = new FakeStore();
    store.officeIdOnRequest = 4L;
    OfficeHistoryService service = new OfficeHistoryService(token -> HEAD, store);

    OfficeHistory history = service.find("head-token", "12");

    assertEquals("Department", history.getOfficeName());
    assertTrue(history.getDecisions().get(0).getComment().contains("Unpaid")
        || history.getDecisions().get(0).getStatus().equals("REJECTED"));
  }

  private static final class FakeStore implements OfficeHistoryService.HistoryStore {
    private long officeIdOnRequest = 1L;
    private long lastOfficeId;

    @Override
    public OfficeHistoryDao.VisibleRequest findVisibleRequest(long requestId) {
      return new OfficeHistoryDao.VisibleRequest(requestId, 7L, "Selam Tesfaye", "UGR/1001/16", 1L);
    }

    @Override
    public boolean requestHasOffice(long requestId, long officeId) {
      return officeId == officeIdOnRequest;
    }

    @Override
    public OfficeHistory findForOffice(
        long studentId,
        long officeId,
        String studentName,
        String universityId,
        String officeName) {
      lastOfficeId = officeId;
      return new OfficeHistory(
          studentName,
          universityId,
          officeName,
          List.of(new OfficeDecision(
              3L, "2025", "graduation", "REJECTED", "Unpaid balance", "2025-06-01T10:00:00", "Yonas Alemu")));
    }
  }
}
