package et.clearpath.service;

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
}
