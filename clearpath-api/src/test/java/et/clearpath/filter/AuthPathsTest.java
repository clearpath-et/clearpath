package et.clearpath.filter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthPathsTest {

  @Test
  void healthRegisterLoginAndVerifyStayPublic() {
    assertTrue(AuthPaths.isPublic("GET", "/api/health"));
    assertTrue(AuthPaths.isPublic("POST", "/api/auth/register"));
    assertTrue(AuthPaths.isPublic("POST", "/api/auth/login"));
    assertTrue(AuthPaths.isPublic("POST", "/api/auth/forgot-password"));
    assertTrue(AuthPaths.isPublic("POST", "/api/auth/reset-password"));
    assertTrue(AuthPaths.isPublic("GET", "/api/verify/CP-2026-AB12CD"));
    assertTrue(AuthPaths.isPublic("GET", "/verify/abc123"));
  }

  @Test
  void privateApisAreNotPublic() {
    assertFalse(AuthPaths.isPublic("GET", "/api/auth/me"));
    assertFalse(AuthPaths.isPublic("POST", "/api/auth/logout"));
    assertFalse(AuthPaths.isPublic("GET", "/api/offices"));
    assertFalse(AuthPaths.isPublic("GET", "/api/departments"));
    assertFalse(AuthPaths.isPublic("GET", "/api/admin/reports/summary"));
    assertFalse(AuthPaths.isPublic("GET", "/api/auth/login"));
  }
}
