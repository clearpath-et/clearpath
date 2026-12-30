package et.clearpath.model;

/**
 * Body for {@code POST /api/auth/forgot-password}.
 */
public final class ForgotPasswordRequest {

  private String universityId;
  private String email;
  private String login;

  public String getUniversityId() {
    return universityId;
  }

  public String getEmail() {
    return email;
  }

  public String getLogin() {
    return login;
  }
}
