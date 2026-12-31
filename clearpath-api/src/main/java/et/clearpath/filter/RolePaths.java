package et.clearpath.filter;

/**
 * Which signed-in role may call each API group. Ownership is still checked later.
 */
public final class RolePaths {

  public static final String STUDENT = "STUDENT";
  public static final String OFFICE_STAFF = "OFFICE_STAFF";
  public static final String DEPARTMENT_HEAD = "DEPARTMENT_HEAD";
  public static final String REGISTRAR = "REGISTRAR";
  public static final String ADMIN = "ADMIN";

  private RolePaths() {
  }

  public static boolean allows(String role, String method, String path) {
    if (role == null || role.isBlank() || path == null) {
      return false;
    }
    String verb = method == null ? "" : method.trim().toUpperCase();
    String clean = clean(path);

    if (AuthPaths.isPublic(verb, clean) || isShared(verb, clean)) {
      return true;
    }
    if (isReportSummary(verb, clean)) {
      return canViewReports(role);
    }
    if (isAdmin(clean)) {
      return ADMIN.equals(role);
    }
    if (isStudentStepRecheck(verb, clean)) {
      return STUDENT.equals(role);
    }
    if (isOffice(clean)) {
      return isOfficeRole(role);
    }
    if (isRegistrar(verb, clean)) {
      return REGISTRAR.equals(role);
    }
    if (isStudent(verb, clean)) {
      return STUDENT.equals(role);
    }
    if (isCertificatePdf(verb, clean)) {
      return STUDENT.equals(role) || REGISTRAR.equals(role);
    }
    if (isSharedRequest(verb, clean)) {
      return STUDENT.equals(role) || isOfficeRole(role) || REGISTRAR.equals(role);
    }
    return true;
  }

  private static boolean isShared(String verb, String path) {
    if ("GET".equals(verb) && "/api/auth/me".equals(path)) {
      return true;
    }
    if ("POST".equals(verb) && "/api/auth/logout".equals(path)) {
      return true;
    }
    if ("POST".equals(verb) && "/api/auth/change-password".equals(path)) {
      return true;
    }
    if ("GET".equals(verb) && "/api/notifications".equals(path)) {
      return true;
    }
    if ("POST".equals(verb) && path.matches("/api/notifications/[^/]+/read")) {
      return true;
    }
    return "GET".equals(verb) && "/api/departments".equals(path);
  }

  /** Only {@code ADMIN} and {@code REGISTRAR} may read the report summary. */
  public static boolean canViewReports(String role) {
    return ADMIN.equals(role) || REGISTRAR.equals(role);
  }

  private static boolean isReportSummary(String verb, String path) {
    return "GET".equals(verb)
        && ("/api/admin/reports/summary".equals(path)
            || "/api/admin/reports/summary.csv".equals(path));
  }

  private static boolean isAdmin(String path) {
    return "/api/admin".equals(path) || path.startsWith("/api/admin/");
  }

  private static boolean isStudentStepRecheck(String verb, String path) {
    return "POST".equals(verb) && path.matches("/api/steps/[^/]+/recheck");
  }

  private static boolean isOffice(String path) {
    return matches(path, "/api/offices")
        || matches(path, "/api/office")
        || matches(path, "/api/steps");
  }

  private static boolean isRegistrar(String verb, String path) {
    if (matches(path, "/api/registrar")) {
      return true;
    }
    return "POST".equals(verb) && path.matches("/api/requests/[^/]+/finalize");
  }

  private static boolean isStudent(String verb, String path) {
    if ("POST".equals(verb) && "/api/requests".equals(path)) {
      return true;
    }
    if ("GET".equals(verb) && "/api/requests/mine".equals(path)) {
      return true;
    }
    return path.matches("/api/requests/[^/]+/(cancel|recheck)");
  }

  private static boolean isSharedRequest(String verb, String path) {
    return "GET".equals(verb) && path.matches("/api/requests/[^/]+");
  }

  private static boolean isCertificatePdf(String verb, String path) {
    return "GET".equals(verb) && path.matches("/api/certificates/[^/]+/pdf");
  }

  private static boolean isOfficeRole(String role) {
    return OFFICE_STAFF.equals(role) || DEPARTMENT_HEAD.equals(role);
  }

  private static boolean matches(String path, String prefix) {
    return prefix.equals(path) || path.startsWith(prefix + "/");
  }

  private static String clean(String path) {
    String value = path.trim();
    if (value.length() > 1 && value.endsWith("/")) {
      return value.substring(0, value.length() - 1);
    }
    return value;
  }
}
