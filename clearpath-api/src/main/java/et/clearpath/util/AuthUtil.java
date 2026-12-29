package et.clearpath.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import et.clearpath.model.ApiException;
import et.clearpath.model.PublicUser;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Signs and verifies JWT session tokens carried in a cookie or Bearer header.
 */
public final class AuthUtil {

  public static final String COOKIE_NAME = "clearpath_token";
  private static final String ISSUER = "clearpath-api";
  private static final String DEV_SECRET = "clearpath-dev-jwt-secret-change-in-prod";

  private AuthUtil() {
  }

  public static String createToken(PublicUser user) {
    Instant now = Instant.now();
    return JWT.create()
        .withIssuer(ISSUER)
        .withSubject(String.valueOf(user.getId()))
        .withClaim("universityId", user.getUniversityId())
        .withClaim("role", user.getRole())
        .withClaim("fullName", user.getFullName())
        .withIssuedAt(Date.from(now))
        .withExpiresAt(Date.from(now.plus(24, ChronoUnit.HOURS)))
        .sign(algorithm());
  }

  public static void setAuthCookie(HttpServletResponse response, String token) {
    String header = String.format(
        "%s=%s; Path=/; Max-Age=86400; HttpOnly; SameSite=Lax",
        COOKIE_NAME,
        token);
    response.addHeader("Set-Cookie", header);
  }

  public static AuthUser requireUser(HttpServletRequest request) {
    String token = extractToken(request);
    if (token == null || token.isBlank()) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
    }
    return verifyToken(token);
  }

  public static AuthUser verifyToken(String token) {
    try {
      JWTVerifier verifier = JWT.require(algorithm()).withIssuer(ISSUER).build();
      DecodedJWT jwt = verifier.verify(token);
      long id = Long.parseLong(jwt.getSubject());
      String universityId = jwt.getClaim("universityId").asString();
      String role = jwt.getClaim("role").asString();
      String fullName = jwt.getClaim("fullName").asString();
      if (role == null || role.isBlank()) {
        throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
      }
      return new AuthUser(id, universityId, role, fullName);
    } catch (JWTVerificationException | NumberFormatException exception) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
    }
  }

  private static String extractToken(HttpServletRequest request) {
    String authHeader = request.getHeader("Authorization");
    if (authHeader != null && authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
      String bearer = authHeader.substring(7).trim();
      if (!bearer.isEmpty()) {
        return bearer;
      }
    }
    Cookie[] cookies = request.getCookies();
    if (cookies == null) {
      return null;
    }
    for (Cookie cookie : cookies) {
      if (COOKIE_NAME.equals(cookie.getName()) && cookie.getValue() != null) {
        return cookie.getValue().trim();
      }
    }
    return null;
  }

  private static Algorithm algorithm() {
    String configured = System.getenv("CLEARPATH_JWT_SECRET");
    String secret = (configured != null && !configured.isBlank()) ? configured : DEV_SECRET;
    return Algorithm.HMAC256(secret);
  }

  public record AuthUser(long id, String universityId, String role, String fullName) {
  }
}
