package et.clearpath.service;

import et.clearpath.config.MailSettings;
import et.clearpath.dao.PasswordResetDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ForgotPasswordRequest;
import et.clearpath.model.PasswordResetMessage;
import et.clearpath.model.ResetPasswordRequest;
import et.clearpath.util.PasswordUtil;
import et.clearpath.util.ResetTokens;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;

/**
 * Starts a password reset and applies a new BCrypt password from a one-time link.
 */
public class PasswordResetService {

  static final String SAME_MESSAGE = "If that account exists, we sent a reset link.";
  static final String MISSING_LOGIN = "Enter your university ID or email.";
  static final String INVALID_LINK = "That reset link is not valid. Request a new one.";
  static final String EXPIRED_LINK = "That reset link has expired. Request a new one.";
  static final String UPDATED = "Your password was updated. Sign in with the new password.";
  static final Duration TOKEN_TTL = Duration.ofHours(1);

  private final ResetStore store;
  private final MailSender mailSender;
  private final MailSettings mailSettings;

  public PasswordResetService() {
    MailSettings settings = MailSettings.fromEnvironment();
    this.store = new DaoStore(new PasswordResetDao());
    this.mailSender = new SmtpMailSender(settings);
    this.mailSettings = settings;
  }

  PasswordResetService(ResetStore store, MailSender mailSender, MailSettings mailSettings) {
    this.store = store;
    this.mailSender = mailSender;
    this.mailSettings = mailSettings;
  }

  public PasswordResetMessage forgot(ForgotPasswordRequest body) {
    String login = first(
        body == null ? null : body.getUniversityId(),
        body == null ? null : body.getEmail(),
        body == null ? null : body.getLogin());
    if (login == null) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, MISSING_LOGIN);
    }
    try {
      PasswordResetDao.ResetAccount account = store.findActiveAccount(login);
      if (account != null) {
        String token = ResetTokens.create();
        store.replaceOpenTokens(account.userId(), ResetTokens.hash(token), Instant.now().plus(TOKEN_TTL));
        sendResetMail(account.email(), token);
      }
      return new PasswordResetMessage(SAME_MESSAGE);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not start a password reset. Try again.");
    }
  }

  public PasswordResetMessage reset(ResetPasswordRequest body) {
    String token = body == null || body.getToken() == null ? "" : body.getToken().trim();
    String password = body == null || body.getPassword() == null ? "" : body.getPassword();
    if (token.isBlank()) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, INVALID_LINK);
    }
    try {
      PasswordUtil.requireLength(password);
    } catch (IllegalArgumentException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
    }
    if (password.length() > 128) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Password is too long.");
    }

    try {
      PasswordResetDao.StoredToken stored = store.findByHash(ResetTokens.hash(token));
      if (stored == null || stored.usedAt() != null) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, INVALID_LINK);
      }
      if (!stored.expiresAt().isAfter(Instant.now())) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, EXPIRED_LINK);
      }
      boolean updated = store.consumeAndSetPassword(
          stored.id(), stored.userId(), PasswordUtil.hash(password));
      if (!updated) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, INVALID_LINK);
      }
      return new PasswordResetMessage(UPDATED);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not update the password. Try again.");
    }
  }

  private void sendResetMail(String email, String token) {
    String link = mailSettings.resetLink(token);
    if (mailSettings.debug()) {
      System.err.println("Password reset link (MAIL_DEBUG): " + link);
    }
    try {
      mailSender.send(
          email,
          "Reset your ClearPath password",
          "Open this link to set a new password. It expires in one hour and works once.\n\n"
              + link
              + "\n");
    } catch (RuntimeException exception) {
      System.err.println("Password reset email was not sent: " + exception.getMessage());
    }
  }

  private static String first(String... values) {
    for (String value : values) {
      if (value != null && !value.isBlank()) {
        return value.trim();
      }
    }
    return null;
  }

  interface ResetStore {
    PasswordResetDao.ResetAccount findActiveAccount(String login) throws SQLException;

    void replaceOpenTokens(long userId, String tokenHash, Instant expiresAt) throws SQLException;

    PasswordResetDao.StoredToken findByHash(String tokenHash) throws SQLException;

    boolean consumeAndSetPassword(long tokenId, long userId, String passwordHash)
        throws SQLException;
  }

  private record DaoStore(PasswordResetDao dao) implements ResetStore {
    @Override
    public PasswordResetDao.ResetAccount findActiveAccount(String login) throws SQLException {
      return dao.findActiveAccount(login);
    }

    @Override
    public void replaceOpenTokens(long userId, String tokenHash, Instant expiresAt)
        throws SQLException {
      dao.replaceOpenTokens(userId, tokenHash, expiresAt);
    }

    @Override
    public PasswordResetDao.StoredToken findByHash(String tokenHash) throws SQLException {
      return dao.findByHash(tokenHash);
    }

    @Override
    public boolean consumeAndSetPassword(long tokenId, long userId, String passwordHash)
        throws SQLException {
      return dao.consumeAndSetPassword(tokenId, userId, passwordHash);
    }
  }
}
