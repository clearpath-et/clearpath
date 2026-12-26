package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Department;
import et.clearpath.model.Office;
import et.clearpath.model.OfficeQueueEntry;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OfficeQueueServiceTest {

  private static final CurrentUser LIBRARY_STAFF =
      new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null,
          new Office(1L, "Library", "LIBRARY"));
  private static final CurrentUser DEPARTMENT_HEAD =
      new CurrentUser(5L, "Rahel Girma", "DEPARTMENT_HEAD",
          new Department(1L, "Computer Science", "CS"),
          new Office(4L, "Department", "DEPARTMENT"));
  private static final OfficeQueueEntry ENTRY = new OfficeQueueEntry(
      1L, 10L, "Selam Tesfaye", "UGR/1001/16", "Computer Science", "Library",
      "LIBRARY", "graduation", "2026", "PENDING", null, "2026-12-23T12:00:00");

  @Test
  void officeStaffQueueIsScopedToTheirOwnOffice() {
    FakeStore store = new FakeStore();
    OfficeQueueService service = new OfficeQueueService(token -> LIBRARY_STAFF, store);

    assertEquals(List.of(ENTRY), service.list("staff-token", "", null));
    assertEquals(1L, store.officeId);
    assertEquals("PENDING", store.status);
  }

  @Test
  void departmentHeadQueueIsScopedToTheirDepartment() {
    FakeStore store = new FakeStore();
    OfficeQueueService service = new OfficeQueueService(token -> DEPARTMENT_HEAD, store);

    service.list("head-token", "Selam", "all");

    assertEquals(1L, store.departmentId);
    assertEquals("Selam", store.search);
    assertEquals("ALL", store.status);
  }

  @Test
  void rejectsUnsupportedRoleAndInvalidFilters() {
    CurrentUser student = new CurrentUser(7L, "Selam", "STUDENT", null, null);
    OfficeQueueService service = new OfficeQueueService(token -> student, new FakeStore());
    ApiException forbidden = assertThrows(
        ApiException.class, () -> service.list("student-token", "", "PENDING"));
    ApiException invalidStatus = assertThrows(
        ApiException.class, () -> new OfficeQueueService(token -> LIBRARY_STAFF, new FakeStore())
            .list("staff-token", "", "WAITING"));

    assertEquals(403, forbidden.getStatus());
    assertEquals(400, invalidStatus.getStatus());
  }

  @Test
  void rejectsMissingSessionAndOverlongSearch() {
    ApiException unauthorized = assertThrows(
        ApiException.class, () -> new OfficeQueueService(token -> null, new FakeStore())
            .list(null, "", null));
    ApiException longSearch = assertThrows(
        ApiException.class,
        () -> new OfficeQueueService(token -> LIBRARY_STAFF, new FakeStore())
            .list("staff-token", "x".repeat(OfficeQueueService.MAX_SEARCH_LENGTH + 1), null));

    assertEquals(401, unauthorized.getStatus());
    assertEquals(400, longSearch.getStatus());
  }

  @Test
  void rejectsMisconfiguredStaffAndDepartmentHeadAssignments() {
    CurrentUser deptTypeStaff = new CurrentUser(12L, "Wrong Role", "OFFICE_STAFF", null,
        new Office(4L, "Department", "DEPARTMENT"));
    CurrentUser registrarTypeStaff = new CurrentUser(13L, "Wrong Role", "OFFICE_STAFF", null,
        new Office(5L, "Registrar", "REGISTRAR"));
    CurrentUser headNoOffice = new CurrentUser(14L, "No Office", "DEPARTMENT_HEAD",
        new Department(1L, "Computer Science", "CS"), null);

    assertEquals(403, assertThrows(
        ApiException.class,
        () -> new OfficeQueueService(token -> deptTypeStaff, new FakeStore())
            .list("staff-token", "", "PENDING")).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class,
        () -> new OfficeQueueService(token -> registrarTypeStaff, new FakeStore())
            .list("staff-token", "", "PENDING")).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class,
        () -> new OfficeQueueService(token -> headNoOffice, new FakeStore())
            .list("head-token", "", "PENDING")).getStatus());
  }

  private static final class FakeStore implements OfficeQueueService.QueueStore {
    private long officeId = -1L;
    private long departmentId = -1L;
    private String search;
    private String status;

    @Override
    public List<OfficeQueueEntry> findForOffice(long id, String query, String filter)
        throws SQLException {
      officeId = id;
      search = query;
      status = filter;
      return List.of(ENTRY);
    }

    @Override
    public List<OfficeQueueEntry> findForDepartment(long id, String query, String filter)
        throws SQLException {
      departmentId = id;
      search = query;
      status = filter;
      return List.of(ENTRY);
    }
  }
}
