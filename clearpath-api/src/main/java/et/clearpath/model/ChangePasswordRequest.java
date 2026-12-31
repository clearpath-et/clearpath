package et.clearpath.model;

/**
 * Body for {@code POST /api/auth/change-password}.
 */
public final class ChangePasswordRequest {

  private String currentPassword;
  private String newPassword;
  private String password;

  public String getCurrentPassword() {
    return currentPassword;
  }

  public String getNewPassword() {
    if (newPassword != null && !newPassword.isBlank()) {
      return newPassword;
    }
    return password;
  }
}
