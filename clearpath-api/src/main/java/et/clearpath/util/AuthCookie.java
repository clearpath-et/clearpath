package et.clearpath.util;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * HttpOnly cookie that holds the login JWT. Page script cannot read it.
 */
public final class AuthCookie {

  public static final String NAME = "clearpath_token";

  private AuthCookie() {
  }

  public static void set(HttpServletRequest request, HttpServletResponse response, String token) {
    response.addCookie(cookie(request, token, (int) JwtUtil.TTL_SECONDS));
  }

  public static void clear(HttpServletRequest request, HttpServletResponse response) {
    response.addCookie(cookie(request, "", 0));
  }

  public static String read(HttpServletRequest request) {
    Cookie[] cookies = request.getCookies();
    if (cookies == null) {
      return null;
    }
    for (Cookie cookie : cookies) {
      if (NAME.equals(cookie.getName())) {
        String value = cookie.getValue();
        return value == null || value.isBlank() ? null : value;
      }
    }
    return null;
  }

  private static Cookie cookie(HttpServletRequest request, String value, int maxAge) {
    Cookie cookie = new Cookie(NAME, value);
    cookie.setHttpOnly(true);
    cookie.setPath("/");
    cookie.setMaxAge(maxAge);
    cookie.setSecure(secure(request));
    cookie.setAttribute("SameSite", "Lax");
    return cookie;
  }

  static boolean secure(HttpServletRequest request) {
    if (request.isSecure()) {
      return true;
    }
    String forwarded = request.getHeader("X-Forwarded-Proto");
    if (forwarded == null || forwarded.isBlank()) {
      return false;
    }
    return "https".equalsIgnoreCase(forwarded.split(",")[0].trim());
  }
}
