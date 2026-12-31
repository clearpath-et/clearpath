package et.clearpath.service;

import et.clearpath.model.AdminOfficeRequest;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Office;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminOfficeServiceTest {

  private static final List<Office> FIVE_OFFICES = List.of(
      new Office(1L, "Library", "LIBRARY"),
      new Office(2L, "Dormitory", "DORMITORY"),
      new Office(3L, "Cafeteria", "CAFETERIA"),
      new Office(4L, "Department", "DEPARTMENT"),
      new Office(5L, "Registrar", "REGISTRAR"));

  @Test
  void adminGetsTheFiveOffices() {
    CurrentUser admin = new CurrentUser(1L, "Hanna Bekele", "ADMIN", null, null);
    AdminOfficeService service = new AdminOfficeService(token -> admin, () -> FIVE_OFFICES);

    List<Office> result = service.listForAdmin("admin-token");

    assertEquals(5, result.size());
    assertEquals("Library", result.get(0).getName());
    assertEquals("LIBRARY", result.get(0).getType());
    assertEquals("Registrar", result.get(4).getName());
    assertEquals("REGISTRAR", result.get(4).getType());
  }

  @Test
  void studentGetsForbidden403() {
    CurrentUser student = new CurrentUser(7L, "Selam Tesfaye", "STUDENT", null, null);
    AdminOfficeService service = new AdminOfficeService(token -> student, () -> FIVE_OFFICES);

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.listForAdmin("student-token"));

    assertEquals(403, error.getStatus());
    assertEquals("Admin access required.", error.getMessage());
  }

  @Test
  void officeStaffGetsForbidden403() {
    CurrentUser staff = new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null, null);
    AdminOfficeService service = new AdminOfficeService(token -> staff, () -> FIVE_OFFICES);

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.listForAdmin("staff-token"));

    assertEquals(403, error.getStatus());
  }

  @Test
  void missingTokenGetsUnauthorized401() {
    AdminOfficeService service = new AdminOfficeService(
        token -> null,
        () -> FIVE_OFFICES);

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.listForAdmin(null));

    assertEquals(401, error.getStatus());
  }

  @Test
  void sqlFailureReturns500() {
    CurrentUser admin = new CurrentUser(1L, "Hanna Bekele", "ADMIN", null, null);
    AdminOfficeService service = new AdminOfficeService(
        token -> admin,
        () -> {
          throw new SQLException("connection failed");
        });

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.listForAdmin("admin-token"));

    assertEquals(500, error.getStatus());
  }

  @Test
  void adminCanAddFinance() {
    CurrentUser admin = new CurrentUser(1L, "Hanna Bekele", "ADMIN", null, null);
    FakeStore store = new FakeStore();
    AdminOfficeService service = new AdminOfficeService(token -> admin, store);
    AdminOfficeRequest body = new AdminOfficeRequest();
    set(body, "name", "Finance");
    set(body, "type", "finance");

    Office created = service.create("admin-token", body);

    assertEquals("Finance", created.getName());
    assertEquals("FINANCE", created.getType());
    assertEquals(1, store.inserted.size());
  }

  @Test
  void registrarTypeIsRejectedAndStudentCannotCreate() {
    CurrentUser admin = new CurrentUser(1L, "Hanna Bekele", "ADMIN", null, null);
    FakeStore store = new FakeStore();
    AdminOfficeService service = new AdminOfficeService(token -> admin, store);
    AdminOfficeRequest registrar = new AdminOfficeRequest();
    set(registrar, "name", "Second Registrar");
    set(registrar, "type", "REGISTRAR");

    ApiException registrarError = assertThrows(
        ApiException.class, () -> service.create("admin-token", registrar));
    assertEquals(400, registrarError.getStatus());
    assertEquals(AdminOfficeService.REGISTRAR_TYPE, registrarError.getMessage());

    CurrentUser student = new CurrentUser(7L, "Selam Tesfaye", "STUDENT", null, null);
    AdminOfficeService studentService = new AdminOfficeService(token -> student, store);
    AdminOfficeRequest finance = new AdminOfficeRequest();
    set(finance, "name", "Finance");
    set(finance, "type", "FINANCE");
    ApiException forbidden = assertThrows(
        ApiException.class, () -> studentService.create("student-token", finance));
    assertEquals(403, forbidden.getStatus());
    assertEquals(0, store.inserted.size());
  }

  @Test
  void duplicateOfficeNameReturnsConflict() {
    CurrentUser admin = new CurrentUser(1L, "Hanna Bekele", "ADMIN", null, null);
    FakeStore store = new FakeStore();
    store.names.add("finance");
    AdminOfficeService service = new AdminOfficeService(token -> admin, store);
    AdminOfficeRequest body = new AdminOfficeRequest();
    set(body, "name", "Finance");
    set(body, "type", "FINANCE");

    ApiException error = assertThrows(ApiException.class, () -> service.create("admin-token", body));

    assertEquals(409, error.getStatus());
    assertEquals(AdminOfficeService.DUPLICATE_NAME, error.getMessage());
  }

  private static void set(Object target, String field, String value) {
    try {
      java.lang.reflect.Field declared = target.getClass().getDeclaredField(field);
      declared.setAccessible(true);
      declared.set(target, value);
    } catch (ReflectiveOperationException exception) {
      throw new IllegalStateException(exception);
    }
  }

  private static final class FakeStore implements AdminOfficeService.OfficeStore {
    private final java.util.ArrayList<Office> inserted = new java.util.ArrayList<>();
    private final java.util.HashSet<String> names = new java.util.HashSet<>();
    private final java.util.HashSet<String> types = new java.util.HashSet<>();

    @Override
    public List<Office> list() {
      return FIVE_OFFICES;
    }

    @Override
    public boolean nameTaken(String name) {
      return names.contains(name.toLowerCase());
    }

    @Override
    public boolean typeTaken(String type) {
      return types.contains(type);
    }

    @Override
    public Office insert(String name, String type) {
      names.add(name.toLowerCase());
      types.add(type);
      Office office = new Office(inserted.size() + 6L, name, type);
      inserted.add(office);
      return office;
    }
  }
}
