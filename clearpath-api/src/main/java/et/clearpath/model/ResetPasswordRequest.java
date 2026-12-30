package et.clearpath.model;

/**
 * Body for {@code POST /api/auth/reset-password}.
 */
public final class ResetPasswordRequest {

  private String token;
  private String password;

  public String getToken() {
    return token;
  }

  public String getPassword() {
    return password;
  }
}
