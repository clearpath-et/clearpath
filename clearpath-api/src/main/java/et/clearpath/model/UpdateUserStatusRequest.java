package et.clearpath.model;

/**
 * JSON body for {@code PATCH /api/admin/users/{id}}.
 */
public final class UpdateUserStatusRequest {

  private Boolean active;

  public Boolean getActive() {
    return active;
  }

  public void setActive(Boolean active) {
    this.active = active;
  }
}
