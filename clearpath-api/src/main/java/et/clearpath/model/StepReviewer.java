package et.clearpath.model;

/**
 * The staff member who decided a step. Private account fields stay out.
 */
public final class StepReviewer {

  private final long id;
  private final String name;

  public StepReviewer(long id, String name) {
    this.id = id;
    this.name = name;
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }
}
