package et.clearpath.util;

import et.clearpath.model.ApiResponse;
import et.clearpath.model.HealthStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
