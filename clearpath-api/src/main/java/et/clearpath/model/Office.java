package et.clearpath.model;

/**
 * One clearance office.
 */
public final class Office {

  private final long id;
  private final String name;
  private final String type;

  public Office(long id, String name, String type) {
    this.id = id;
    this.name = name;
    this.type = type;
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getType() {
    return type;
  }
}
