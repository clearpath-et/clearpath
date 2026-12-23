package et.clearpath.util;

import et.clearpath.model.ApiResponse;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.HealthStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonUtilTest {

  @Test
  void successUsesData() {
    String json = JsonUtil.toJson(ApiResponse.ok(new HealthStatus("ok")));
    assertEquals("{\"success\":true,\"data\":{\"status\":\"ok\"}}", json);
  }

  @Test
  void failureUsesError() {
    String json = JsonUtil.toJson(ApiResponse.fail("University ID is already registered."));
    assertEquals(
        "{\"success\":false,\"error\":\"University ID is already registered.\"}",
        json);
  }

  @Test
  void pendingStepKeepsEmptyDecisionFields() {
    String json = JsonUtil.toJson(new ClearanceStep(
        1L, 1L, "Library", "LIBRARY", "PENDING", null, null, null));
    assertTrue(json.contains("\"comment\":null"));
    assertTrue(json.contains("\"reviewer\":null"));
    assertTrue(json.contains("\"decidedAt\":null"));
    assertTrue(!json.contains("password"));
  }
}
