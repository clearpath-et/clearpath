package et.clearpath.model;

/**
 * How many requests are still pending at one office.
 */
public final class OfficePending {

  private final long id;
  private final String name;
  private final int pending;

  public OfficePending(long id, String name, int pending) {
    this.id = id;
    this.name = name;
    this.pending = pending;
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public int getPending() {
    return pending;
  }
}
