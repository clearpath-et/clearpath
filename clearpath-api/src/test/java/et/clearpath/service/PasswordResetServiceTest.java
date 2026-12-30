package et.clearpath.service;

import et.clearpath.config.MailSettings;
import et.clearpath.dao.PasswordResetDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ForgotPasswordRequest;
import et.clearpath.model.PasswordResetMessage;
import et.clearpath.model.ResetPasswordRequest;
import et.clearpath.util.PasswordUtil;
import et.clearpath.util.ResetTokens;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordResetServiceTest {

  @Test
  void unknownAccountGetsTheSameForgotMessage() {
    FakeStore store = new FakeStore();
    CapturingMail mail = new CapturingMail();
    PasswordResetService service = service(store, mail);

    store.account = new PasswordResetDao.ResetAccount(7L, "selam@aau.edu.et");
    PasswordResetMessage known = service.forgot(login("UGR/1001/16"));
    store.account = null;
    PasswordResetMessage missing = service.forgot(login("nobody@clearpath.local"));

    assertEquals(PasswordResetService.SAME_MESSAGE, known.getMessage());
    assertEquals(known.getMessage(), missing.getMessage());
    assertEquals(1, mail.bodies.size());
  }

  @Test
  void validLinkSetsANewPasswordOnce() {
    FakeStore store = new FakeStore();
    store.account = new PasswordResetDao.ResetAccount(7L, "selam@aau.edu.et");
    CapturingMail mail = new CapturingMail();
    PasswordResetService service = service(store, mail);

    service.forgot(login("UGR/1001/16"));
    String token = mail.token();
    PasswordResetMessage updated = service.reset(reset(token, "NewPass123!"));

    assertEquals(PasswordResetService.UPDATED, updated.getMessage());
    assertTrue(PasswordUtil.matches("NewPass123!", store.passwordHash));
    assertNotEquals(token, store.lastHash);

    ApiException reused = assertThrows(ApiException.class, () -> service.reset(reset(token, "OtherPass123!")));
    assertEquals(400, reused.getStatus());
    assertEquals(PasswordResetService.INVALID_LINK, reused.getMessage());
  }

  @Test
  void expiredLinkFailsWithAClearMessage() {
    FakeStore store = new FakeStore();
    store.account = new PasswordResetDao.ResetAccount(7L, "selam@aau.edu.et");
    CapturingMail mail = new CapturingMail();
    PasswordResetService service = service(store, mail);

    service.forgot(login("selam@aau.edu.et"));
    String token = mail.token();
    store.expire(ResetTokens.hash(token));

    ApiException error = assertThrows(ApiException.class, () -> service.reset(reset(token, "NewPass123!")));
    assertEquals(400, error.getStatus());
    assertEquals(PasswordResetService.EXPIRED_LINK, error.getMessage());
    assertFalse(PasswordUtil.matches("NewPass123!", store.passwordHash == null ? "" : store.passwordHash));
  }

  @Test
  void missingLoginIsRejected() {
    PasswordResetService service = service(new FakeStore(), new CapturingMail());
    ApiException error = assertThrows(ApiException.class, () -> service.forgot(new ForgotPasswordRequest()));
    assertEquals(400, error.getStatus());
    assertEquals(PasswordResetService.MISSING_LOGIN, error.getMessage());
  }

  private static PasswordResetService service(FakeStore store, CapturingMail mail) {
    return new PasswordResetService(store, mail, MailSettings.withoutSmtp());
  }

  private static ForgotPasswordRequest login(String value) {
    ForgotPasswordRequest body = new ForgotPasswordRequest();
    set(body, "login", value);
    return body;
  }

  private static ResetPasswordRequest reset(String token, String password) {
    ResetPasswordRequest body = new ResetPasswordRequest();
    set(body, "token", token);
    set(body, "password", password);
    return body;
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

  private static final class CapturingMail implements MailSender {
    private final List<String> bodies = new ArrayList<>();

    @Override
    public void send(String to, String subject, String body) {
      bodies.add(body);
    }

    String token() {
      String body = bodies.get(bodies.size() - 1);
      int start = body.indexOf("token=") + "token=".length();
      return body.substring(start).trim();
    }
  }

  private static final class FakeStore implements PasswordResetService.ResetStore {
    private PasswordResetDao.ResetAccount account;
    private final Map<String, PasswordResetDao.StoredToken> tokens = new HashMap<>();
    private String lastHash;
    private String passwordHash;
    private long nextId = 1;

    @Override
    public PasswordResetDao.ResetAccount findActiveAccount(String login) {
      return account;
    }

    @Override
    public void replaceOpenTokens(long userId, String tokenHash, Instant expiresAt) {
      tokens.replaceAll((hash, stored) -> stored.usedAt() == null
          ? new PasswordResetDao.StoredToken(stored.id(), stored.userId(), stored.expiresAt(), Instant.now())
          : stored);
      lastHash = tokenHash;
      tokens.put(tokenHash, new PasswordResetDao.StoredToken(nextId++, userId, expiresAt, null));
    }

    @Override
    public PasswordResetDao.StoredToken findByHash(String tokenHash) {
      return tokens.get(tokenHash);
    }

    @Override
    public boolean consumeAndSetPassword(long tokenId, long userId, String passwordHash) {
      for (Map.Entry<String, PasswordResetDao.StoredToken> entry : tokens.entrySet()) {
        PasswordResetDao.StoredToken stored = entry.getValue();
        if (stored.id() == tokenId && stored.usedAt() == null && stored.expiresAt().isAfter(Instant.now())) {
          tokens.put(
              entry.getKey(),
              new PasswordResetDao.StoredToken(stored.id(), stored.userId(), stored.expiresAt(), Instant.now()));
          this.passwordHash = passwordHash;
          return true;
        }
      }
      return false;
    }

    void expire(String tokenHash) {
      PasswordResetDao.StoredToken stored = tokens.get(tokenHash);
      tokens.put(
          tokenHash,
          new PasswordResetDao.StoredToken(
              stored.id(), stored.userId(), Instant.now().minusSeconds(5), stored.usedAt()));
    }
  }
}
