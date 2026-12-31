package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Department;
import et.clearpath.model.Office;
import et.clearpath.model.OfficeQueueEntry;
import et.clearpath.model.OfficeQueuePage;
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

    var page = service.list("staff-token", "", null, null, null);
    assertEquals(List.of(ENTRY), page.getItems());
    assertEquals(1, page.getTotal());
    assertEquals(1, page.getPage());
    assertEquals(OfficeQueueService.DEFAULT_PAGE_SIZE, page.getPageSize());
    assertEquals(1L, store.officeId);
    assertEquals("PENDING", store.status);
    assertEquals(1, store.page);
    assertEquals(OfficeQueueService.DEFAULT_PAGE_SIZE, store.pageSize);
  }

  @Test
  void departmentHeadQueueIsScopedToTheirDepartment() {
    FakeStore store = new FakeStore();
    OfficeQueueService service = new OfficeQueueService(token -> DEPARTMENT_HEAD, store);

    service.list("head-token", "Selam", "all", "2", "10");

    assertEquals(1L, store.departmentId);
    assertEquals("Selam", store.search);
    assertEquals("ALL", store.status);
    assertEquals(2, store.page);
    assertEquals(10, store.pageSize);
  }

  @Test
  void rejectsUnsupportedRoleAndInvalidFilters() {
    CurrentUser student = new CurrentUser(7L, "Selam", "STUDENT", null, null);
    OfficeQueueService service = new OfficeQueueService(token -> student, new FakeStore());
    ApiException forbidden = assertThrows(
        ApiException.class, () -> service.list("student-token", "", "PENDING", null, null));
    ApiException invalidStatus = assertThrows(
        ApiException.class, () -> new OfficeQueueService(token -> LIBRARY_STAFF, new FakeStore())
            .list("staff-token", "", "WAITING", null, null));

    assertEquals(403, forbidden.getStatus());
    assertEquals(400, invalidStatus.getStatus());
  }

  @Test
  void rejectsMissingSessionAndOverlongSearch() {
    ApiException unauthorized = assertThrows(
        ApiException.class, () -> new OfficeQueueService(token -> null, new FakeStore())
            .list(null, "", null, null, null));
    ApiException longSearch = assertThrows(
        ApiException.class,
        () -> new OfficeQueueService(token -> LIBRARY_STAFF, new FakeStore())
            .list("staff-token", "x".repeat(OfficeQueueService.MAX_SEARCH_LENGTH + 1), null, null, null));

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
            .list("staff-token", "", "PENDING", null, null)).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class,
        () -> new OfficeQueueService(token -> registrarTypeStaff, new FakeStore())
            .list("staff-token", "", "PENDING", null, null)).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class,
        () -> new OfficeQueueService(token -> headNoOffice, new FakeStore())
            .list("head-token", "", "PENDING", null, null)).getStatus());
  }

  @Test
  void rejectsInvalidPageAndPageSize() {
    OfficeQueueService service = new OfficeQueueService(token -> LIBRARY_STAFF, new FakeStore());
    assertEquals(400, assertThrows(
        ApiException.class, () -> service.list("staff-token", "", "PENDING", "0", "20")).getStatus());
    assertEquals(400, assertThrows(
        ApiException.class, () -> service.list("staff-token", "", "PENDING", "1", "0")).getStatus());
    assertEquals(400, assertThrows(
        ApiException.class, () -> service.list("staff-token", "", "PENDING", "1", "101")).getStatus());
  }

  private static final class FakeStore implements OfficeQueueService.QueueStore {
    private long officeId = -1L;
    private long departmentId = -1L;
    private String search;
    private String status;
    private int page;
    private int pageSize;

    @Override
    public OfficeQueuePage findForOffice(
        long id, String query, String filter, int pageNumber, int size)
        throws SQLException {
      officeId = id;
      search = query;
      status = filter;
      page = pageNumber;
      pageSize = size;
      return new OfficeQueuePage(List.of(ENTRY), 1, pageNumber, size);
    }

    @Override
    public OfficeQueuePage findForDepartment(
        long id, String query, String filter, int pageNumber, int size)
        throws SQLException {
      departmentId = id;
      search = query;
      status = filter;
      page = pageNumber;
      pageSize = size;
      return new OfficeQueuePage(List.of(ENTRY), 1, pageNumber, size);
    }
  }
}
