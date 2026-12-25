package et.clearpath.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import et.clearpath.model.OfficeStepItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfficeStepItemAdapterTest {

  @Test
  void writesNullableStepFieldsExplicitlyWithoutPrivateUserData() {
    OfficeStepItem item = new OfficeStepItem(
        10L, 1L, "Selam Tesfaye", "UGR/1001/16", "Computer Science",
        "graduation", "2026", "IN_PROGRESS", "2026-12-25T09:00:00",
        1L, "Library", "LIBRARY", "PENDING", null, null, null);

    JsonObject json = JsonParser.parseString(JsonUtil.toJson(item)).getAsJsonObject();

    assertEquals(10L, json.get("id").getAsLong());
    assertEquals("PENDING", json.get("status").getAsString());
    assertTrue(json.has("comment") && json.get("comment").isJsonNull());
    assertTrue(json.has("reviewer") && json.get("reviewer").isJsonNull());
    assertTrue(json.has("decidedAt") && json.get("decidedAt").isJsonNull());
    assertTrue(!json.has("email") && !json.has("phone") && !json.has("passwordHash"));
  }
}
