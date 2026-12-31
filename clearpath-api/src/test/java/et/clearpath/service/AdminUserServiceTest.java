package et.clearpath.service;

import et.clearpath.model.AdminUser;
import et.clearpath.model.AdminUserRequest;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Office;
import et.clearpath.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminUserServiceTest {

  private static final CurrentUser ADMIN = new CurrentUser(1L, "Hanna Bekele", "ADMIN", null, null);
  private static final CurrentUser STUDENT = new CurrentUser(7L, "Selam Tesfaye", "STUDENT", null, null);
  private static final Office LIBRARY = new Office(1L, "Library", "LIBRARY");

  @Test
  void adminCreatesLibraryStaffTiedToTheLibraryOffice() {
    FakeStore store = new FakeStore();
    AdminUserService service = new AdminUserService(token -> ADMIN, store);

    AdminUser created = service.create("admin-token", libraryStaff("LIB/0002", "library.two@clearpath.local"));

    assertEquals("OFFICE_STAFF", created.getRole());
    assertEquals(1L, created.getOfficeId());
    assertTrue(created.isActive());
    assertTrue(PasswordUtil.matches("Library123!", store.lastHash));
  }

  @Test
  void nonAdminGetsForbidden() {
    AdminUserService service = new AdminUserService(token -> STUDENT, new FakeStore());

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.create("student-token", libraryStaff("LIB/0002", "library.two@clearpath.local")));

    assertEquals(403, error.getStatus());
  }

  @Test
  void disabledUserIsMarkedInactive() {
    FakeStore store = new FakeStore();
    store.add(staff(9L, true));
    AdminUserService service = new AdminUserService(token -> ADMIN, store);

    AdminUser disabled = service.disable("admin-token", "9");

    assertFalse(disabled.isActive());
  }

  @Test
  void adminCanEnableADisabledUser() {
    FakeStore store = new FakeStore();
    store.add(staff(9L, false));
    AdminUserService service = new AdminUserService(token -> ADMIN, store);

    AdminUser enabled = service.enable("admin-token", "9");

    assertTrue(enabled.isActive());
  }

  @Test
  void lastActiveAdminCannotBeDisabled() {
    FakeStore store = new FakeStore();
    store.add(new AdminUser(1L, "ADM/0001", "Hanna Bekele", "admin@clearpath.local", "+251 911000001",
        "ADMIN", null, null, true));
    store.activeAdmins = 1;
    AdminUserService service = new AdminUserService(token -> ADMIN, store);

    ApiException error = assertThrows(ApiException.class, () -> service.disable("admin-token", "1"));

    assertEquals(409, error.getStatus());
    assertEquals(AdminUserService.LAST_ADMIN, error.getMessage());
    assertTrue(store.findById(1L).isActive());
  }

  @Test
  void adminCanEditAUserWithoutReturningAHash() {
    FakeStore store = new FakeStore();
    store.add(staff(9L, true));
    AdminUserService service = new AdminUserService(token -> ADMIN, store);
    AdminUserRequest body = libraryStaff("LIB/0002", "library.two@clearpath.local");
    set(body, "fullName", "New Library Staff");
    set(body, "password", "");

    AdminUser updated = service.update("admin-token", "9", body);

    assertEquals("New Library Staff", updated.getFullName());
    assertEquals("LIB/0002", updated.getUniversityId());
  }

  private static AdminUser staff(long id, boolean active) {
    return new AdminUser(
        id, "LIB/0002", "Library Two", "library.two@clearpath.local", "+251 911000222",
        "OFFICE_STAFF", null, 1L, active);
  }

  private static AdminUserRequest libraryStaff(String universityId, String email) {
    AdminUserRequest body = new AdminUserRequest();
    set(body, "universityId", universityId);
    set(body, "fullName", "Library Two");
    set(body, "email", email);
    set(body, "phone", "+251 911000222");
    set(body, "password", "Library123!");
    set(body, "role", "OFFICE_STAFF");
    setLong(body, "officeId", 1L);
    return body;
  }

  private static void set(Object target, String field, String value) {
    try {
      Field declared = target.getClass().getDeclaredField(field);
      declared.setAccessible(true);
      declared.set(target, value);
    } catch (ReflectiveOperationException exception) {
      throw new IllegalStateException(exception);
    }
  }

  private static void setLong(Object target, String field, Long value) {
    try {
      Field declared = target.getClass().getDeclaredField(field);
      declared.setAccessible(true);
      declared.set(target, value);
    } catch (ReflectiveOperationException exception) {
      throw new IllegalStateException(exception);
    }
  }

  private static final class FakeStore implements AdminUserService.UserStore {
    private final List<AdminUser> users = new ArrayList<>();
    private String lastHash;
    private int activeAdmins = 1;
    private long nextId = 20;

    void add(AdminUser user) {
      users.add(user);
    }

    @Override
    public List<AdminUser> list() {
      return List.copyOf(users);
    }

    @Override
    public AdminUser findById(long userId) {
      return users.stream().filter(user -> user.getId() == userId).findFirst().orElse(null);
    }

    @Override
    public boolean universityIdTaken(String universityId, Long exceptUserId) {
      return users.stream().anyMatch(user ->
          user.getUniversityId().equals(universityId)
              && (exceptUserId == null || user.getId() != exceptUserId));
    }

    @Override
    public boolean emailTaken(String email, Long exceptUserId) {
      return users.stream().anyMatch(user ->
          user.getEmail().equals(email) && (exceptUserId == null || user.getId() != exceptUserId));
    }

    @Override
    public boolean departmentExists(long departmentId) {
      return departmentId == 1L;
    }

    @Override
    public Office findOffice(long officeId) {
      return officeId == 1L ? LIBRARY : null;
    }

    @Override
    public int countActiveAdmins() {
      return activeAdmins;
    }

    @Override
    public AdminUser insert(
        String universityId,
        String fullName,
        String email,
        String phone,
        String passwordHash,
        String role,
        Long departmentId,
        Long officeId) {
      lastHash = passwordHash;
      AdminUser created = new AdminUser(
          nextId++, universityId, fullName, email, phone, role, departmentId, officeId, true);
      users.add(created);
      return created;
    }

    @Override
    public AdminUser update(
        long userId,
        String universityId,
        String fullName,
        String email,
        String phone,
        String passwordHash,
        String role,
        Long departmentId,
        Long officeId) {
      for (int i = 0; i < users.size(); i++) {
        if (users.get(i).getId() == userId) {
          AdminUser current = users.get(i);
          AdminUser updated = new AdminUser(
              userId, universityId, fullName, email, phone, role, departmentId, officeId, current.isActive());
          users.set(i, updated);
          return updated;
        }
      }
      return null;
    }

    @Override
    public AdminUser disable(long userId) {
      for (int i = 0; i < users.size(); i++) {
        AdminUser current = users.get(i);
        if (current.getId() == userId) {
          AdminUser disabled = new AdminUser(
              current.getId(),
              current.getUniversityId(),
              current.getFullName(),
              current.getEmail(),
              current.getPhone(),
              current.getRole(),
              current.getDepartmentId(),
              current.getOfficeId(),
              false);
          users.set(i, disabled);
          return disabled;
        }
      }
      return null;
    }

    @Override
    public AdminUser enable(long userId) {
      for (int i = 0; i < users.size(); i++) {
        AdminUser current = users.get(i);
        if (current.getId() == userId) {
          AdminUser enabled = new AdminUser(
              current.getId(),
              current.getUniversityId(),
              current.getFullName(),
              current.getEmail(),
              current.getPhone(),
              current.getRole(),
              current.getDepartmentId(),
              current.getOfficeId(),
              true);
          users.set(i, enabled);
          return enabled;
        }
      }
      return null;
    }
  }
}
