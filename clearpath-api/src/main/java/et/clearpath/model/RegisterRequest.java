package et.clearpath.model;

/**
 * Body for {@code POST /api/auth/register}.
 */
public final class RegisterRequest {

  private String universityId;
  private String fullName;
  private String email;
  private String phone;
  private Long departmentId;
  private String password;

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

  public Long getDepartmentId() {
    return departmentId;
  }

  public String getPassword() {
    return password;
  }
}
