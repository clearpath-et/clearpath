package et.clearpath.model;

/**
 * Result returned after the registrar finalizes a clearance request and issues its certificate.
 */
public final class FinalizeResult {

  private final long requestId;
  private final String status;
  private final String completedAt;
  private final String verificationCode;
  private final String issuedAt;

  public FinalizeResult(
      long requestId,
      String status,
      String completedAt,
      String verificationCode,
      String issuedAt) {
    this.requestId = requestId;
    this.status = status;
    this.completedAt = completedAt;
    this.verificationCode = verificationCode;
    this.issuedAt = issuedAt;
  }

  public long getRequestId() {
    return requestId;
  }

  public String getStatus() {
    return status;
  }

  public String getCompletedAt() {
    return completedAt;
  }

  public String getVerificationCode() {
    return verificationCode;
  }

  public String getIssuedAt() {
    return issuedAt;
  }
}
