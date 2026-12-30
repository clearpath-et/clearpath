package et.clearpath.model;

import java.util.List;

/**
 * A submitted clearance request and its office steps.
 */
public final class ClearanceRequest {

  private final long id;
  private final String type;
  private final String academicYear;
  private final String status;
  private final String submittedAt;
  private final List<ClearanceStep> steps;
  private final String verificationCode;

  public ClearanceRequest(
      long id,
      String type,
      String academicYear,
      String status,
      String submittedAt,
      List<ClearanceStep> steps) {
    this(id, type, academicYear, status, submittedAt, steps, null);
  }

  public ClearanceRequest(
      long id,
      String type,
      String academicYear,
      String status,
      String submittedAt,
      List<ClearanceStep> steps,
      String verificationCode) {
    this.id = id;
    this.type = type;
    this.academicYear = academicYear;
    this.status = status;
    this.submittedAt = submittedAt;
    this.steps = steps;
    this.verificationCode = verificationCode;
  }

  public long getId() {
    return id;
  }

  public String getType() {
    return type;
  }

  public String getAcademicYear() {
    return academicYear;
  }

  public String getStatus() {
    return status;
  }

  public String getSubmittedAt() {
    return submittedAt;
  }

  public List<ClearanceStep> getSteps() {
    return steps;
  }

  public String getVerificationCode() {
    return verificationCode;
  }
}
