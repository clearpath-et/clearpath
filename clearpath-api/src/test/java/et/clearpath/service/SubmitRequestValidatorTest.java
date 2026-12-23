package et.clearpath.service;

import com.google.gson.Gson;
import et.clearpath.model.ApiException;
import et.clearpath.model.SubmitRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SubmitRequestValidatorTest {

  private static final Gson GSON = new Gson();

  @Test
  void acceptsTheThreeRequestTypes() {
    for (String type : new String[] {"semester-end", "graduation", "withdrawal"}) {
      SubmitRequestValidator.ValidSubmit valid = SubmitRequestValidator.validate(body(type, "2026"));
      assertEquals(type, valid.type());
      assertEquals("2026", valid.academicYear());
    }
  }

  @Test
  void trimsAndLowercasesTheType() {
    SubmitRequestValidator.ValidSubmit valid =
        SubmitRequestValidator.validate(body(" Graduation ", " 2026 "));
    assertEquals("graduation", valid.type());
    assertEquals("2026", valid.academicYear());
  }

  @Test
  void rejectsAnUnknownType() {
    ApiException error = assertThrows(
        ApiException.class,
        () -> SubmitRequestValidator.validate(body("transfer", "2026")));
    assertEquals(400, error.getStatus());
    assertEquals("Choose semester-end, graduation, or withdrawal.", error.getMessage());
  }

  @Test
  void rejectsABadAcademicYear() {
    ApiException error = assertThrows(
        ApiException.class,
        () -> SubmitRequestValidator.validate(body("graduation", "26")));
    assertEquals(400, error.getStatus());
    assertEquals("Enter the academic year as four digits, like 2026.", error.getMessage());
  }

  private static SubmitRequest body(String type, String academicYear) {
    String json = "{\"type\":\"" + type + "\",\"academicYear\":\"" + academicYear + "\"}";
    return GSON.fromJson(json, SubmitRequest.class);
  }
}
