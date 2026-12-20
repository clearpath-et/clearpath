package et.clearpath.service;

import et.clearpath.model.HealthStatus;

/**
 * Health-check business logic (kept thin for the Day 1 starter).
 */
public class HealthService {

  public HealthStatus check() {
    return new HealthStatus("ok");
  }
}
