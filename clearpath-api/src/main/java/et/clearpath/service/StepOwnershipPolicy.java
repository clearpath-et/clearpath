package et.clearpath.service;

import et.clearpath.filter.RolePaths;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Enforces office and department ownership for clearance step access and decisions.
 *
 * <p>This policy sits next to {@code RoleFilter} (both are required): {@code RoleFilter} gates
 * routes by role, while this policy verifies the signed-in reviewer owns the specific office
 * (or, for {@code DEPARTMENT_HEAD}, the {@code DEPARTMENT} step for their own department).
 * Decisions check it once up front and again inside the database transaction under row lock.
 */
public final class StepOwnershipPolicy {

  public static final String UNAUTHORIZED = "Sign in to continue.";
  public static final String ROLE_FORBIDDEN =
      "Only office staff or department heads can review steps.";
  public static final String NO_OFFICE = "Your account is not assigned to an office.";
  public static final String NO_DEPARTMENT = "Your account is not assigned to a department.";
  public static final String WRONG_OFFICE_TYPE =
      "Your account is not assigned to a reviewable office.";
  public static final String STEP_FORBIDDEN =
      "You cannot access clearance steps for another office.";

  private static final String OFFICE_TYPE_DEPARTMENT = "DEPARTMENT";
  private static final String OFFICE_TYPE_REGISTRAR = "REGISTRAR";

  private StepOwnershipPolicy() {
  }

  public static CurrentUser requireReviewer(CurrentUser user) {
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, UNAUTHORIZED);
    }
    String role = user.getRole();
    if (RolePaths.OFFICE_STAFF.equals(role)) {
      if (user.getOffice() == null) {
        throw forbidden(NO_OFFICE);
      }
      if (!isReviewableStaffOfficeType(user.getOffice().getType())) {
        throw forbidden(WRONG_OFFICE_TYPE);
      }
      return user;
    }
    if (RolePaths.DEPARTMENT_HEAD.equals(role)) {
      if (user.getOffice() == null || !OFFICE_TYPE_DEPARTMENT.equals(user.getOffice().getType())) {
        throw forbidden(NO_OFFICE);
      }
      if (user.getDepartment() == null) {
        throw forbidden(NO_DEPARTMENT);
      }
      return user;
    }
    throw forbidden(ROLE_FORBIDDEN);
  }

  public static boolean canDecide(
      CurrentUser user, long stepOfficeId, String stepOfficeType, Long studentDepartmentId) {
    if (user == null || user.getOffice() == null) {
      return false;
    }
    String role = user.getRole();
    String userOfficeType = user.getOffice().getType();
    if (RolePaths.DEPARTMENT_HEAD.equals(role)) {
      return OFFICE_TYPE_DEPARTMENT.equals(stepOfficeType)
          && OFFICE_TYPE_DEPARTMENT.equals(userOfficeType)
          && user.getOffice().getId() == stepOfficeId
          && user.getDepartment() != null
          && studentDepartmentId != null
          && user.getDepartment().getId() == studentDepartmentId;
    }
    if (RolePaths.OFFICE_STAFF.equals(role)) {
      return isReviewableStaffOfficeType(userOfficeType)
          && userOfficeType.equals(stepOfficeType)
          && user.getOffice().getId() == stepOfficeId;
    }
    return false;
  }

  public static void requireCanDecide(
      CurrentUser user, long stepOfficeId, String stepOfficeType, Long studentDepartmentId) {
    if (!canDecide(user, stepOfficeId, stepOfficeType, studentDepartmentId)) {
      throw forbidden(STEP_FORBIDDEN);
    }
  }

  private static boolean isReviewableStaffOfficeType(String officeType) {
    return officeType != null
        && !officeType.isBlank()
        && !OFFICE_TYPE_DEPARTMENT.equals(officeType)
        && !OFFICE_TYPE_REGISTRAR.equals(officeType);
  }

  private static ApiException forbidden(String message) {
    return new ApiException(HttpServletResponse.SC_FORBIDDEN, message);
  }
}
