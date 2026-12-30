package et.clearpath.model;

/**
 * Body for admin create and edit. Password is required on create and optional on edit.
 */
public final class AdminUserRequest {

  private String universityId;
  private String fullName;
  private String email;
  private String phone;
  private String password;
  private String role;
  private Long departmentId;
  private Long officeId;

  public String getUniversityId() {
    return universityId;
  }

  public String getFullName() {
    return fullName;
  }

  public String getEmail() {
    return email;
  }

  public String getPhone() {
    return phone;
  }

  public String getPassword() {
    return password;
  }

  public String getRole() {
    return role;
  }

  public Long getDepartmentId() {
    return departmentId;
  }

  public Long getOfficeId() {
    return officeId;
  }
}
