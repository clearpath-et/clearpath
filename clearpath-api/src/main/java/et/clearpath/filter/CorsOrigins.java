package et.clearpath.filter;

/**
 * Browser origins that may call the API with the login cookie.
 */
public final class CorsOrigins {

  public static final String LOCALHOST = "http://localhost:3000";
  public static final String LOOPBACK = "http://127.0.0.1:3000";

  private CorsOrigins() {
  }

  public static boolean allows(String origin) {
    if (origin == null) {
      return false;
    }
    String clean = origin.trim();
    return LOCALHOST.equals(clean) || LOOPBACK.equals(clean);
  }
}
