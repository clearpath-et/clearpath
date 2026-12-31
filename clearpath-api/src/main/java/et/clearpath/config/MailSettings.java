package et.clearpath.config;

/**
 * SMTP settings for password-reset and clearance mail. The password is never written to logs.
 */
public final class MailSettings {

  final String host;
  final int port;
  final String user;
  final String password;
  final String from;
  final boolean startTls;
  final boolean debug;
  final String webOrigin;

  MailSettings(
      String host,
      int port,
      String user,
      String password,
      String from,
      boolean startTls,
      boolean debug,
      String webOrigin) {
    this.host = host;
    this.port = port;
    this.user = user;
    this.password = password;
    this.from = from;
    this.startTls = startTls;
    this.debug = debug;
    this.webOrigin = webOrigin;
  }

  public static MailSettings withoutSmtp() {
    return parse(null, "587", null, null, null, "true", "false", "http://localhost:3000");
  }

  public static MailSettings fromEnvironment() {
    return parse(
        System.getenv("CLEARPATH_SMTP_HOST"),
        System.getenv("CLEARPATH_SMTP_PORT"),
        System.getenv("CLEARPATH_SMTP_USER"),
        System.getenv("CLEARPATH_SMTP_PASSWORD"),
        System.getenv("CLEARPATH_SMTP_FROM"),
        System.getenv("CLEARPATH_SMTP_STARTTLS"),
        System.getenv("CLEARPATH_MAIL_DEBUG"),
        System.getenv("CLEARPATH_WEB_ORIGIN"));
  }

  public static MailSettings parse(
      String host,
      String port,
      String user,
      String password,
      String from,
      String startTls,
      String debug,
      String webOrigin) {
    String cleanHost = blankToNull(host);
    int cleanPort = 587;
    if (port != null && !port.isBlank()) {
      try {
        cleanPort = Integer.parseInt(port.trim());
      } catch (NumberFormatException exception) {
        throw new IllegalStateException("CLEARPATH_SMTP_PORT must be a number.");
      }
    }
    String origin = blankToNull(webOrigin);
    if (origin == null) {
      origin = "http://localhost:3000";
    }
    if (origin.endsWith("/")) {
      origin = origin.substring(0, origin.length() - 1);
    }
    String cleanFrom = blankToNull(from);
    if (cleanFrom == null) {
      cleanFrom = "noreply@clearpath.local";
    }
    return new MailSettings(
        cleanHost,
        cleanPort,
        blankToNull(user),
        password,
        cleanFrom,
        startTls == null || startTls.isBlank() || Boolean.parseBoolean(startTls.trim()),
        debug != null && Boolean.parseBoolean(debug.trim()),
        origin);
  }

  public boolean smtpReady() {
    return host != null;
  }

  public boolean debug() {
    return debug;
  }

  public String host() {
    return host;
  }

  public int port() {
    return port;
  }

  public String user() {
    return user;
  }

  public String password() {
    return password;
  }

  public String from() {
    return from;
  }

  public boolean startTls() {
    return startTls;
  }

  public String resetLink(String token) {
    return webOrigin + "/reset-password?token=" + token;
  }

  public String webOrigin() {
    return webOrigin;
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }
}
