package et.clearpath.model;

/**
 * Body for {@code POST /api/auth/login}.
 */
public final class LoginRequest {

  private String universityId;
  private String email;
  private String login;
  private String password;

  public String getUniversityId() {
    return universityId;
  }

  public String getEmail() {
    return email;
  }

  public String getLogin() {
    return login;
  }

  public String getPassword() {
    return password;
  }
}
