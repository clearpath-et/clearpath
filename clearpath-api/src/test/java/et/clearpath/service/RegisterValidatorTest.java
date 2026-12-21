package et.clearpath.service;

import com.google.gson.Gson;
import et.clearpath.model.ApiException;
import et.clearpath.model.RegisterRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterValidatorTest {

  private static final Gson GSON = new Gson();

  @Test
  void acceptsBothPhoneFormats() {
    assertTrue(RegisterValidator.PHONE.matcher("+251 911000101").matches());
    assertTrue(RegisterValidator.PHONE.matcher("0712345678").matches());
  }

  @Test
  void acceptsAValidBody() {
    RegisterValidator.ValidRegister valid = RegisterValidator.validate(
        request("+251 911000101", "Student123!"));
    assertEquals("UGR/2002/16", valid.universityId());
    assertEquals(1L, valid.departmentId());
  }

  @Test
  void rejectsABadPhone() {
    RegisterRequest body = request("+251911000101", "Student123!");
    ApiException error = assertThrows(ApiException.class, () -> RegisterValidator.validate(body));
    assertEquals(400, error.getStatus());
    assertTrue(error.getMessage().contains("+251 9XXXXXXXX"));
  }

  @Test
  void rejectsAShortPassword() {
    RegisterRequest body = request("+251 911000101", "short");
    ApiException error = assertThrows(ApiException.class, () -> RegisterValidator.validate(body));
    assertEquals(400, error.getStatus());
    assertEquals("Password must be at least 8 characters.", error.getMessage());
  }

  private static RegisterRequest request(String phone, String password) {
    String json = """
        {
          "universityId": "UGR/2002/16",
          "fullName": "Lina Bekele",
          "email": "lina@clearpath.local",
          "phone": "%s",
          "departmentId": 1,
          "password": "%s"
        }
        """.formatted(phone, password);
    return GSON.fromJson(json, RegisterRequest.class);
  }
}
