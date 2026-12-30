package et.clearpath.filter;

/**
 * Paths that stay open when nobody is logged in.
 */
public final class AuthPaths {

  private AuthPaths() {
  }

  public static boolean isPublic(String method, String path) {
    if (method == null || path == null) {
      return false;
    }
    String verb = method.trim().toUpperCase();
    String clean = path.trim();
    if ("GET".equals(verb) && "/api/health".equals(clean)) {
      return true;
    }
    if ("POST".equals(verb) && "/api/auth/register".equals(clean)) {
      return true;
    }
    if ("POST".equals(verb) && "/api/auth/login".equals(clean)) {
      return true;
    }
    if ("POST".equals(verb) && "/api/auth/forgot-password".equals(clean)) {
      return true;
    }
    if ("POST".equals(verb) && "/api/auth/reset-password".equals(clean)) {
      return true;
    }
    if ("GET".equals(verb) && clean.matches("/api/verify/[^/]+")) {
      return true;
    }
    return "GET".equals(verb) && clean.startsWith("/verify/");
  }
}
