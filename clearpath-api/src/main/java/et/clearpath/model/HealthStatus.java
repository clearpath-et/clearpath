package et.clearpath.model;

/**
 * Payload for {@code GET /api/health}.
 */
public final class HealthStatus {

  private final String status;

  public HealthStatus(String status) {
    this.status = status;
  }

  public String getStatus() {
    return status;
  }
}
