package et.clearpath.model;

/**
 * Public certificate check. Invalid answers never include a name or date.
 */
public final class VerifyResult {

  private final boolean valid;
  private final String studentName;
  private final String issuedAt;

  private VerifyResult(boolean valid, String studentName, String issuedAt) {
    this.valid = valid;
    this.studentName = studentName;
    this.issuedAt = issuedAt;
  }

  public static VerifyResult valid(String studentName, String issuedAt) {
    return new VerifyResult(true, studentName, issuedAt);
  }

  public static VerifyResult invalid() {
    return new VerifyResult(false, null, null);
  }

  public boolean isValid() {
    return valid;
  }

  public String getStudentName() {
    return studentName;
  }

  public String getIssuedAt() {
    return issuedAt;
  }
}
