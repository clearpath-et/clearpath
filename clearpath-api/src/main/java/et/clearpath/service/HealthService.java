package et.clearpath.service;

import et.clearpath.model.ApiResponse;
import et.clearpath.model.HealthStatus;

/**
 * Health-check business logic (kept thin for the Day 1 starter).
 */
public class HealthService {

  public ApiResponse<HealthStatus> check() {
    return ApiResponse.ok(new HealthStatus("ok"));
  }
}
