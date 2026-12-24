package et.clearpath.filter;

/**
 * Browser origins that may call the API with the login cookie.
 * Local Next.js stays allowed. Extra deployed origins come from CLEARPATH_WEB_ORIGIN.
 */
public final class CorsOrigins {

  public static final String LOCALHOST = "http://localhost:3000";
  public static final String LOOPBACK = "http://127.0.0.1:3000";

  private CorsOrigins() {
  }

  public static boolean allows(String origin) {
    return allows(origin, System.getenv("CLEARPATH_WEB_ORIGIN"));
  }

  static boolean allows(String origin, String configured) {
    if (origin == null) {
      return false;
    }
    String clean = origin.trim();
    if (LOCALHOST.equals(clean) || LOOPBACK.equals(clean)) {
      return true;
    }
    if (configured == null || configured.isBlank()) {
      return false;
    }
    for (String allowed : configured.split(",")) {
      if (clean.equals(allowed.trim())) {
        return true;
      }
    }
    return false;
  }
}
