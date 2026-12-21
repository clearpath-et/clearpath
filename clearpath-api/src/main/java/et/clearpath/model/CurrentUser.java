package et.clearpath.model;

/**
 * Signed-in user fields. The password hash is never included.
 */
public final class CurrentUser {

  private final long id;
  private final String name;
  private final String role;
  private final Department department;
  private final Office office;

  public CurrentUser(long id, String name, String role, Department department, Office office) {
    this.id = id;
    this.name = name;
    this.role = role;
    this.department = department;
    this.office = office;
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getRole() {
    return role;
  }

  public Department getDepartment() {
    return department;
  }

  public Office getOffice() {
    return office;
  }
}
