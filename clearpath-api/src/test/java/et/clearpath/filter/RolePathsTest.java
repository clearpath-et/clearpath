package et.clearpath.filter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RolePathsTest {

  @Test
  void everyRoleKeepsSharedAccountApis() {
    for (String role : new String[] {
        "STUDENT", "OFFICE_STAFF", "DEPARTMENT_HEAD", "REGISTRAR", "ADMIN"}) {
      assertTrue(RolePaths.allows(role, "GET", "/api/auth/me"));
      assertTrue(RolePaths.allows(role, "POST", "/api/auth/logout"));
      assertTrue(RolePaths.allows(role, "POST", "/api/auth/change-password"));
      assertTrue(RolePaths.allows(role, "GET", "/api/departments"));
      assertTrue(RolePaths.allows(role, "GET", "/api/notifications"));
      assertTrue(RolePaths.allows(role, "POST", "/api/notifications/9/read"));
    }
  }

  @Test
  void studentCannotCallOfficeRegistrarOrAdminApis() {
    assertFalse(RolePaths.allows("STUDENT", "GET", "/api/offices"));
    assertFalse(RolePaths.allows("STUDENT", "GET", "/api/office/steps"));
    assertFalse(RolePaths.allows("STUDENT", "POST", "/api/steps/4/approve"));
    assertFalse(RolePaths.allows("STUDENT", "GET", "/api/registrar/requests"));
    assertFalse(RolePaths.allows("STUDENT", "GET", "/api/admin/offices"));
    assertFalse(RolePaths.allows("STUDENT", "GET", "/api/admin/reports/summary"));
  }

  @Test
  void studentStillReachesOwnRequestApis() {
    assertTrue(RolePaths.allows("STUDENT", "POST", "/api/requests"));
    assertTrue(RolePaths.allows("STUDENT", "GET", "/api/requests/mine"));
    assertTrue(RolePaths.allows("STUDENT", "GET", "/api/requests/12"));
    assertTrue(RolePaths.allows("STUDENT", "GET", "/api/certificates/12/pdf"));
    assertTrue(RolePaths.allows("STUDENT", "POST", "/api/steps/4/recheck"));
    assertTrue(RolePaths.allows("STUDENT", "POST", "/api/requests/12/cancel"));
    assertFalse(RolePaths.allows("OFFICE_STAFF", "POST", "/api/requests/12/cancel"));
    assertFalse(RolePaths.allows("STUDENT", "GET", "/api/office/history"));
    assertFalse(RolePaths.allows("STUDENT", "GET", "/api/steps/4/recheck"));
    assertFalse(RolePaths.allows("STUDENT", "POST", "/api/steps/4/reject"));
    assertFalse(RolePaths.allows("OFFICE_STAFF", "POST", "/api/steps/4/recheck"));
    assertFalse(RolePaths.allows("DEPARTMENT_HEAD", "POST", "/api/steps/4/recheck"));
    assertFalse(RolePaths.allows("REGISTRAR", "POST", "/api/steps/4/recheck"));
    assertFalse(RolePaths.allows("ADMIN", "POST", "/api/steps/4/recheck"));
    assertTrue(RolePaths.allows("OFFICE_STAFF", "GET", "/api/requests/12"));
    assertTrue(RolePaths.allows("DEPARTMENT_HEAD", "GET", "/api/requests/12"));
    assertTrue(RolePaths.allows("REGISTRAR", "GET", "/api/requests/12"));
    assertTrue(RolePaths.allows("REGISTRAR", "GET", "/api/certificates/12/pdf"));
    assertFalse(RolePaths.allows("ADMIN", "GET", "/api/requests/12"));
    assertFalse(RolePaths.allows("ADMIN", "GET", "/api/certificates/12/pdf"));
    assertFalse(RolePaths.allows("OFFICE_STAFF", "GET", "/api/certificates/12/pdf"));
    assertFalse(RolePaths.allows("DEPARTMENT_HEAD", "GET", "/api/certificates/12/pdf"));
  }

  @Test
  void officeStaffAndDepartmentHeadReachOfficeApis() {
    assertTrue(RolePaths.allows("OFFICE_STAFF", "GET", "/api/offices"));
    assertTrue(RolePaths.allows("OFFICE_STAFF", "GET", "/api/office/steps"));
    assertTrue(RolePaths.allows("OFFICE_STAFF", "GET", "/api/office/queue"));
    assertTrue(RolePaths.allows("OFFICE_STAFF", "GET", "/api/office/history"));
    assertTrue(RolePaths.allows("DEPARTMENT_HEAD", "GET", "/api/office/history"));
    assertTrue(RolePaths.allows("DEPARTMENT_HEAD", "GET", "/api/offices"));
    assertTrue(RolePaths.allows("DEPARTMENT_HEAD", "GET", "/api/office/queue"));
    assertTrue(RolePaths.allows("DEPARTMENT_HEAD", "POST", "/api/steps/4/reject"));
    assertFalse(RolePaths.allows("OFFICE_STAFF", "GET", "/api/admin/offices"));
    assertFalse(RolePaths.allows("DEPARTMENT_HEAD", "GET", "/api/registrar/requests"));
    assertFalse(RolePaths.allows("OFFICE_STAFF", "GET", "/api/requests/mine"));
  }

  @Test
  void registrarReachesFinalApprovalApis() {
    assertTrue(RolePaths.allows("REGISTRAR", "GET", "/api/registrar/requests"));
    assertTrue(RolePaths.allows("REGISTRAR", "POST", "/api/requests/12/finalize"));
    assertTrue(RolePaths.allows("REGISTRAR", "GET", "/api/admin/reports/summary"));
    assertTrue(RolePaths.allows("REGISTRAR", "GET", "/api/admin/reports/summary.csv"));
    assertFalse(RolePaths.allows("REGISTRAR", "POST", "/api/admin/reports/summary"));
    assertFalse(RolePaths.allows("STUDENT", "GET", "/api/admin/reports/summary.csv"));
    assertFalse(RolePaths.allows("REGISTRAR", "GET", "/api/admin/offices"));
    assertFalse(RolePaths.allows("REGISTRAR", "GET", "/api/offices"));
    assertFalse(RolePaths.allows("REGISTRAR", "GET", "/api/admin/users"));
    assertFalse(RolePaths.allows("OFFICE_STAFF", "GET", "/api/admin/reports/summary"));
    assertFalse(RolePaths.allows("DEPARTMENT_HEAD", "GET", "/api/admin/reports/summary"));
    assertFalse(RolePaths.allows("STUDENT", "POST", "/api/requests/12/finalize"));
  }

  @Test
  void adminReachesUserManagementApis() {
    assertTrue(RolePaths.allows("ADMIN", "GET", "/api/admin/offices"));
    assertTrue(RolePaths.allows("ADMIN", "POST", "/api/admin/offices"));
    assertFalse(RolePaths.allows("STUDENT", "POST", "/api/admin/offices"));
    assertTrue(RolePaths.allows("ADMIN", "GET", "/api/admin/users"));
    assertTrue(RolePaths.allows("ADMIN", "POST", "/api/admin/users"));
    assertTrue(RolePaths.allows("ADMIN", "PUT", "/api/admin/users/9"));
    assertTrue(RolePaths.allows("ADMIN", "POST", "/api/admin/users/9/disable"));
    assertTrue(RolePaths.allows("ADMIN", "POST", "/api/admin/users/9/enable"));
    assertTrue(RolePaths.allows("ADMIN", "GET", "/api/admin/reports/summary"));
    assertTrue(RolePaths.allows("ADMIN", "GET", "/api/admin/reports/summary.csv"));
    assertFalse(RolePaths.allows("ADMIN", "GET", "/api/offices"));
    assertFalse(RolePaths.allows("STUDENT", "GET", "/api/admin/users"));
  }
}
