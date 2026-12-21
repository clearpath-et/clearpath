package et.clearpath.util;

import et.clearpath.model.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

  private static final String SECRET = "clearpath-test-secret";

  @Test
  void createdTokenKeepsTheUserId() {
    String token = JwtUtil.create(SECRET, 17L, "STUDENT", Instant.now().plusSeconds(60));
    assertEquals(17L, JwtUtil.requireUserId(SECRET, token));
  }

  @Test
  void createdTokenKeepsTheRole() {
    String token = JwtUtil.create(SECRET, 17L, "STUDENT", Instant.now().plusSeconds(60));
    JwtUtil.Session session = JwtUtil.requireSession(SECRET, token);
    assertEquals(17L, session.userId());
    assertEquals("STUDENT", session.role());
  }

  @Test
  void tamperedTokenIsRejected() {
    String token = JwtUtil.create(SECRET, 17L, "STUDENT", Instant.now().plusSeconds(60));
    ApiException error = assertThrows(
        ApiException.class,
        () -> JwtUtil.requireUserId(SECRET, token + "x"));
    assertEquals(401, error.getStatus());
    assertEquals("Sign in to continue.", error.getMessage());
  }

  @Test
  void expiredTokenIsRejected() {
    String token = JwtUtil.create(SECRET, 17L, "STUDENT", Instant.now().minusSeconds(5));
    ApiException error = assertThrows(
        ApiException.class,
        () -> JwtUtil.requireUserId(SECRET, token));
    assertEquals(401, error.getStatus());
  }
}
