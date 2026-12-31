package et.clearpath.model;

/**
 * Body for {@code POST /api/admin/offices}.
 */
public final class AdminOfficeRequest {

  private String name;
  private String type;

  public String getName() {
    return name;
  }

  public String getType() {
    return type;
  }
}
