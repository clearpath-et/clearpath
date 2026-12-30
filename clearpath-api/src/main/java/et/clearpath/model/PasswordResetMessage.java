package et.clearpath.model;

/**
 * The same public answer after every forgot-password request.
 */
public final class PasswordResetMessage {

  private final String message;

  public PasswordResetMessage(String message) {
    this.message = message;
  }

  public String getMessage() {
    return message;
  }
}
