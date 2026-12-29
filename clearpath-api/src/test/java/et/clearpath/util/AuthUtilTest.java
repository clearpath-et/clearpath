package et.clearpath.util;

import et.clearpath.model.ApiException;
import et.clearpath.model.PublicUser;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthUtilTest {

  @Test
  void tokenRoundTripsUserClaims() {
    PublicUser user = new PublicUser(1L, "ADM/0001", "Hanna Bekele", "admin@clearpath.local", "ADMIN", true);
    String token = AuthUtil.createToken(user);

    AuthUtil.AuthUser decoded = AuthUtil.verifyToken(token);
    assertEquals(1L, decoded.id());
    assertEquals("ADM/0001", decoded.universityId());
    assertEquals("ADMIN", decoded.role());
    assertEquals("Hanna Bekele", decoded.fullName());
  }

  @Test
  void invalidTokenThrowsUnauthorized() {
    ApiException error = assertThrows(
        ApiException.class,
        () -> AuthUtil.verifyToken("not-a-valid-jwt"));
    assertEquals(HttpServletResponse.SC_UNAUTHORIZED, error.getStatus());
  }
}
