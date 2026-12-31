package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.ChangePasswordRequest;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.PasswordResetMessage;
import et.clearpath.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChangePasswordServiceTest {

  private static final CurrentUser STUDENT =
      new CurrentUser(7L, "Selam Tesfaye", "STUDENT", null, null);

  @Test
  void oldPasswordFailsAndNewPasswordWorksAfterTheChange() {
    FakeStore store = new FakeStore(PasswordUtil.hash("Selam123!"));
    ChangePasswordService service = new ChangePasswordService(token -> STUDENT, store);

    PasswordResetMessage result = service.change("student-token", body("Selam123!", "Campus123!"));

    assertEquals(ChangePasswordService.UPDATED, result.getMessage());
    assertFalse(PasswordUtil.matches("Selam123!", store.hash));
    assertTrue(PasswordUtil.matches("Campus123!", store.hash));
  }

  @Test
  void wrongCurrentPasswordDoesNotChangeTheHash() {
    String original = PasswordUtil.hash("Selam123!");
    FakeStore store = new FakeStore(original);
    ChangePasswordService service = new ChangePasswordService(token -> STUDENT, store);

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.change("student-token", body("Wrong123!", "Campus123!")));

    assertEquals(400, error.getStatus());
    assertEquals(ChangePasswordService.WRONG_CURRENT, error.getMessage());
    assertEquals(original, store.hash);
    assertEquals(0, store.updates);
  }

  @Test
  void shortNewPasswordIsRejected() {
    FakeStore store = new FakeStore(PasswordUtil.hash("Selam123!"));
    ChangePasswordService service = new ChangePasswordService(token -> STUDENT, store);

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.change("student-token", body("Selam123!", "short")));

    assertEquals(400, error.getStatus());
    assertEquals("Password must be at least 8 characters.", error.getMessage());
    assertEquals(0, store.updates);
  }

  @Test
  void missingSessionAndBlankFieldsStayUnchanged() {
    FakeStore store = new FakeStore(PasswordUtil.hash("Selam123!"));
    ChangePasswordService signedOut = new ChangePasswordService(token -> null, store);
    assertEquals(401, assertThrows(
        ApiException.class,
        () -> signedOut.change(null, body("Selam123!", "Campus123!"))).getStatus());

    ChangePasswordService service = new ChangePasswordService(token -> STUDENT, store);
    assertEquals(400, assertThrows(
        ApiException.class,
        () -> service.change("student-token", body("", "Campus123!"))).getStatus());
    assertEquals(0, store.updates);
  }

  private static ChangePasswordRequest body(String currentPassword, String newPassword) {
    ChangePasswordRequest request = new ChangePasswordRequest();
    set(request, "currentPassword", currentPassword);
    set(request, "newPassword", newPassword);
    return request;
  }

  private static void set(Object target, String field, String value) {
    try {
      Field declared = target.getClass().getDeclaredField(field);
      declared.setAccessible(true);
      declared.set(target, value);
    } catch (ReflectiveOperationException exception) {
      throw new IllegalStateException(exception);
    }
  }

  private static final class FakeStore implements ChangePasswordService.PasswordStore {
    private String hash;
    private int updates;

    private FakeStore(String hash) {
      this.hash = hash;
    }

    @Override
    public String findPasswordHash(long userId) {
      return hash;
    }

    @Override
    public boolean updatePasswordHash(long userId, String passwordHash) {
      updates++;
      hash = passwordHash;
      return true;
    }
  }
}
