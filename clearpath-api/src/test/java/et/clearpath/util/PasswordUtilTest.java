package et.clearpath.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

  @Test
  void samePasswordMatches() {
    String hash = PasswordUtil.hash("Student123!");
    assertTrue(PasswordUtil.matches("Student123!", hash));
  }

  @Test
  void wrongPasswordDoesNotMatch() {
    String hash = PasswordUtil.hash("Student123!");
    assertFalse(PasswordUtil.matches("WrongPass1", hash));
  }

  @Test
  void hashIsNotThePlainPassword() {
    String password = "Student123!";
    String hash = PasswordUtil.hash(password);
    assertNotEquals(password, hash);
    assertTrue(hash.startsWith("$2a$"));
  }

  @Test
  void shortPasswordIsRejectedBeforeHashing() {
    IllegalArgumentException error = assertThrows(
        IllegalArgumentException.class,
        () -> PasswordUtil.hash("short"));
    assertTrue(error.getMessage().contains("at least 8"));
  }
}
