package et.clearpath.model;

/**
 * User row returned to the admin users management page.
 */
public final class AdminUserItem {

  private final long id;
  private final String universityId;
  private final String fullName;
  private final String email;
  private final String phone;
  private final String role;
  private final Long officeId;
  private final String officeName;
  private final Long departmentId;
  private final String departmentName;
  private final boolean active;

  public AdminUserItem(
      long id,
      String universityId,
      String fullName,
      String email,
      String phone,
      String role,
      Long officeId,
      String officeName,
      Long departmentId,
      String departmentName,
      boolean active) {
    this.id = id;
    this.universityId = universityId;
    this.fullName = fullName;
    this.email = email;
    this.phone = phone;
    this.role = role;
    this.officeId = officeId;
    this.officeName = officeName;
    this.departmentId = departmentId;
    this.departmentName = departmentName;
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

  public Long getOfficeId() {
    return officeId;
  }

  public String getOfficeName() {
    return officeName;
  }

  public Long getDepartmentId() {
    return departmentId;
  }

  public String getDepartmentName() {
    return departmentName;
  }

  public boolean isActive() {
    return active;
  }
}
