package et.clearpath.model;

/**
 * One department a student can choose at register.
 */
public final class Department {

  private final long id;
  private final String name;
  private final String code;

  public Department(long id, String name, String code) {
    this.id = id;
    this.name = name;
    this.code = code;
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getCode() {
    return code;
  }
}
