package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.CreateUserRequest;
import et.clearpath.model.UpdateUserStatusRequest;
import et.clearpath.util.AuthUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminUserServiceTest {

  private final AdminUserService service = new AdminUserService();

  @Test
  void nonAdminIsRejectedWithForbidden() {
    AuthUtil.AuthUser staff = new AuthUtil.AuthUser(2L, "LIB/0001", "OFFICE_STAFF", "Yonas Alemu");
    ApiException error = assertThrows(
        ApiException.class,
        () -> service.requireAdmin(staff));
    assertEquals(HttpServletResponse.SC_FORBIDDEN, error.getStatus());
  }

  @Test
  void adminIsAllowed() {
    AuthUtil.AuthUser admin = new AuthUtil.AuthUser(1L, "ADM/0001", "ADMIN", "Hanna Bekele");
    service.requireAdmin(admin);
  }

  @Test
  void validStaffUserPassesValidation() {
    CreateUserRequest body = new CreateUserRequest();
    body.setUniversityId("LIB/0002");
    body.setFullName("Biniyam Tesfaye");
    body.setEmail("biniyam@clearpath.local");
    body.setPhone("+251 911000222");
    body.setPassword("StaffPass123!");
    body.setRole("OFFICE_STAFF");
    body.setOfficeId(1L);

    AdminUserService.ValidatedCreateUser validated = service.validateCreate(body);
    assertEquals("LIB/0002", validated.universityId());
    assertEquals("OFFICE_STAFF", validated.role());
    assertEquals(1L, validated.officeId());
  }

  @Test
  void officeStaffWithoutOfficeIsRejected() {
    CreateUserRequest body = new CreateUserRequest();
    body.setUniversityId("LIB/0002");
    body.setFullName("Biniyam Tesfaye");
    body.setEmail("biniyam@clearpath.local");
    body.setPhone("+251 911000222");
    body.setPassword("StaffPass123!");
    body.setRole("OFFICE_STAFF");

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.validateCreate(body));
    assertEquals(HttpServletResponse.SC_BAD_REQUEST, error.getStatus());
    assertTrue(error.getMessage().contains("office"));
  }

  @Test
  void adminCannotDisableOwnAccount() {
    AuthUtil.AuthUser admin = new AuthUtil.AuthUser(1L, "ADM/0001", "ADMIN", "Hanna Bekele");
    UpdateUserStatusRequest body = new UpdateUserStatusRequest();
    body.setActive(false);

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.validateStatusUpdate(1L, admin, body));
    assertEquals(HttpServletResponse.SC_BAD_REQUEST, error.getStatus());
  }

  @Test
  void adminCanDisableAndEnableAnotherUser() {
    AuthUtil.AuthUser admin = new AuthUtil.AuthUser(1L, "ADM/0001", "ADMIN", "Hanna Bekele");

    UpdateUserStatusRequest disable = new UpdateUserStatusRequest();
    disable.setActive(false);
    assertFalse(service.validateStatusUpdate(2L, admin, disable));

    UpdateUserStatusRequest enable = new UpdateUserStatusRequest();
    enable.setActive(true);
    assertTrue(service.validateStatusUpdate(2L, admin, enable));
  }
}
