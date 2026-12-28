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
    PublicUser user = new PublicUser(7L, "UGR/1001/16", "Selam Tesfaye", "selam@clearpath.local", "STUDENT", true);
    String token = AuthUtil.createToken(user);

    AuthUtil.AuthUser decoded = AuthUtil.verifyToken(token);
    assertEquals(7L, decoded.id());
    assertEquals("UGR/1001/16", decoded.universityId());
    assertEquals("STUDENT", decoded.role());
    assertEquals("Selam Tesfaye", decoded.fullName());
  }

  @Test
  void invalidTokenThrowsUnauthorized() {
    ApiException error = assertThrows(
        ApiException.class,
        () -> AuthUtil.verifyToken("not-a-valid-jwt"));
    assertEquals(HttpServletResponse.SC_UNAUTHORIZED, error.getStatus());
  }
}
