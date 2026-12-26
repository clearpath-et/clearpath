package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Department;
import et.clearpath.model.Office;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StepOwnershipPolicyTest {

  private static final CurrentUser LIBRARY_STAFF =
      new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null,
          new Office(1L, "Library", "LIBRARY"));
  private static final CurrentUser MISCONFIGURED_DEPT_STAFF =
      new CurrentUser(12L, "Wrong Role", "OFFICE_STAFF", null,
          new Office(4L, "Department", "DEPARTMENT"));
  private static final CurrentUser MISCONFIGURED_REG_STAFF =
      new CurrentUser(13L, "Wrong Role", "OFFICE_STAFF", null,
          new Office(5L, "Registrar", "REGISTRAR"));
  private static final CurrentUser CS_HEAD =
      new CurrentUser(5L, "Rahel Girma", "DEPARTMENT_HEAD",
          new Department(1L, "Computer Science", "CS"),
          new Office(4L, "Department", "DEPARTMENT"));
  private static final CurrentUser HEAD_NO_DEPT =
      new CurrentUser(14L, "No Dept", "DEPARTMENT_HEAD", null,
          new Office(4L, "Department", "DEPARTMENT"));
  private static final CurrentUser HEAD_NO_OFFICE =
      new CurrentUser(15L, "No Office", "DEPARTMENT_HEAD",
          new Department(1L, "Computer Science", "CS"), null);
  private static final CurrentUser STAFF_NO_OFFICE =
      new CurrentUser(16L, "No Office", "OFFICE_STAFF", null, null);
  private static final CurrentUser STUDENT =
      new CurrentUser(7L, "Selam Tesfaye", "STUDENT",
          new Department(1L, "Computer Science", "CS"), null);
  private static final CurrentUser REGISTRAR =
      new CurrentUser(6L, "Samuel Abebe", "REGISTRAR", null,
          new Office(5L, "Registrar", "REGISTRAR"));
  private static final CurrentUser ADMIN =
      new CurrentUser(1L, "Hanna Bekele", "ADMIN", null, null);

  @Test
  void libraryStaffOwnsOnlyLibrarySteps() {
    assertTrue(StepOwnershipPolicy.canDecide(LIBRARY_STAFF, 1L, "LIBRARY", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(LIBRARY_STAFF, 2L, "DORMITORY", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(LIBRARY_STAFF, 3L, "CAFETERIA", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(LIBRARY_STAFF, 4L, "DEPARTMENT", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(LIBRARY_STAFF, 5L, "REGISTRAR", 1L));
  }

  @Test
  void officeStaffCannotReviewDepartmentOrRegistrarSteps() {
    ApiException deptError = assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(MISCONFIGURED_DEPT_STAFF));
    ApiException regError = assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(MISCONFIGURED_REG_STAFF));

    assertEquals(403, deptError.getStatus());
    assertEquals(403, regError.getStatus());
    assertFalse(StepOwnershipPolicy.canDecide(MISCONFIGURED_DEPT_STAFF, 4L, "DEPARTMENT", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(MISCONFIGURED_REG_STAFF, 5L, "REGISTRAR", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(MISCONFIGURED_DEPT_STAFF, 4L, "LIBRARY", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(LIBRARY_STAFF, 1L, "DORMITORY", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(LIBRARY_STAFF, 1L, null, 1L));
    assertFalse(StepOwnershipPolicy.canDecide(LIBRARY_STAFF, 1L, " ", 1L));
  }

  @Test
  void rejectsNullOrBlankStaffOfficeType() {
    CurrentUser nullTypeStaff =
        new CurrentUser(17L, "Null Type", "OFFICE_STAFF", null,
            new Office(1L, "Unknown", null));
    CurrentUser blankTypeStaff =
        new CurrentUser(18L, "Blank Type", "OFFICE_STAFF", null,
            new Office(1L, "Blank", "   "));

    assertEquals(403, assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(nullTypeStaff)).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(blankTypeStaff)).getStatus());
    assertFalse(StepOwnershipPolicy.canDecide(nullTypeStaff, 1L, null, 1L));
    assertFalse(StepOwnershipPolicy.canDecide(blankTypeStaff, 1L, "   ", 1L));
  }

  @Test
  void departmentHeadOwnsOnlyDepartmentStepForTheirDepartment() {
    assertDoesNotThrow(() -> StepOwnershipPolicy.requireReviewer(CS_HEAD));
    assertTrue(StepOwnershipPolicy.canDecide(CS_HEAD, 4L, "DEPARTMENT", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(CS_HEAD, 4L, "DEPARTMENT", 2L));
    assertFalse(StepOwnershipPolicy.canDecide(CS_HEAD, 4L, "DEPARTMENT", null));
    assertFalse(StepOwnershipPolicy.canDecide(CS_HEAD, 1L, "LIBRARY", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(CS_HEAD, 2L, "DORMITORY", 1L));
    assertFalse(StepOwnershipPolicy.canDecide(CS_HEAD, 9L, "DEPARTMENT", 1L));
  }

  @Test
  void rejectsMissingAssignmentsAndNonOfficeRoles() {
    assertEquals(401, assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(null)).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(STAFF_NO_OFFICE)).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(HEAD_NO_DEPT)).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(HEAD_NO_OFFICE)).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(STUDENT)).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(REGISTRAR)).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class, () -> StepOwnershipPolicy.requireReviewer(ADMIN)).getStatus());
  }
}
