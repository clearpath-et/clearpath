package et.clearpath.model;

/**
 * One account as the admin screens may see it. The password hash is never included.
 */
public final class AdminUser {

  private final long id;
  private final String universityId;
  private final String fullName;
  private final String email;
  private final String phone;
  private final String role;
  private final Long departmentId;
  private final Long officeId;
  private final boolean active;

  public AdminUser(
      long id,
      String universityId,
      String fullName,
      String email,
      String phone,
      String role,
      Long departmentId,
      Long officeId,
      boolean active) {
    this.id = id;
    this.universityId = universityId;
    this.fullName = fullName;
    this.email = email;
    this.phone = phone;
    this.role = role;
    this.departmentId = departmentId;
    this.officeId = officeId;
    this.active = active;
  }

  public long getId() {
    return id;
  }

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

  public String getRole() {
    return role;
  }

  public Long getDepartmentId() {
    return departmentId;
  }

  public Long getOfficeId() {
    return officeId;
  }

  public boolean isActive() {
    return active;
  }
}
