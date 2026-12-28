package et.clearpath.model;

/**
 * Certificate summary embedded on a completed clearance request response.
 */
public final class CertificateSummary {

  private final long id;
  private final String verificationCode;
  private final String issuedAt;

  public CertificateSummary(long id, String verificationCode, String issuedAt) {
    this.id = id;
    this.verificationCode = verificationCode;
    this.issuedAt = issuedAt;
  }

  public long getId() {
    return id;
  }

  public String getVerificationCode() {
    return verificationCode;
  }

  public String getIssuedAt() {
    return issuedAt;
  }
}
