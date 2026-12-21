package et.clearpath.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import et.clearpath.model.ApiException;
import jakarta.servlet.http.HttpServletResponse;

import java.time.Instant;
import java.util.Date;

/**
 * Creates and checks the signed login token.
 */
public final class JwtUtil {

  public static final long TTL_SECONDS = 8 * 60 * 60;
  private static final String ISSUER = "clearpath";
  private static final int MIN_SECRET_LENGTH = 16;

  private JwtUtil() {
  }

  public static String create(long userId, String role) {
    return create(secret(), userId, role, Instant.now().plusSeconds(TTL_SECONDS));
  }

  public static long requireUserId(String token) {
    return requireSession(token).userId();
  }

  public static Session requireSession(String token) {
    return requireSession(secret(), token);
  }

  public static void requireSecret() {
    secret();
  }

  static String create(String secret, long userId, String role, Instant expiresAt) {
    return JWT.create()
        .withIssuer(ISSUER)
        .withSubject(Long.toString(userId))
        .withClaim("role", role)
        .withIssuedAt(Date.from(expiresAt.minusSeconds(TTL_SECONDS)))
        .withExpiresAt(Date.from(expiresAt))
        .sign(Algorithm.HMAC256(secret));
  }

  static long requireUserId(String secret, String token) {
    return requireSession(secret, token).userId();
  }

  static Session requireSession(String secret, String token) {
    if (token == null || token.isBlank()) {
      throw unauthorized();
    }
    try {
      DecodedJWT jwt = JWT.require(Algorithm.HMAC256(secret))
          .withIssuer(ISSUER)
          .build()
          .verify(token);
      String role = jwt.getClaim("role").asString();
      if (role == null || role.isBlank()) {
        throw unauthorized();
      }
      return new Session(Long.parseLong(jwt.getSubject()), role);
    } catch (JWTVerificationException | NumberFormatException exception) {
      throw unauthorized();
    }
  }

  public record Session(long userId, String role) {
  }

  private static String secret() {
    String value = System.getenv("CLEARPATH_JWT_SECRET");
    if (value == null || value.isBlank() || value.length() < MIN_SECRET_LENGTH) {
      throw new IllegalStateException(
          "Missing or short CLEARPATH_JWT_SECRET. Use at least 16 characters.");
    }
    return value;
  }

  private static ApiException unauthorized() {
    return new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
  }
}
