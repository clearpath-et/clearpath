package et.clearpath.model;

/**
 * One office step on a clearance request. The password hash is never included.
 */
public final class ClearanceStep {

  private final long id;
  private final long officeId;
  private final String officeName;
  private final String officeType;
  private final String status;
  private final String comment;
  private final StepReviewer reviewer;
  private final String decidedAt;

  public ClearanceStep(
      long id,
      long officeId,
      String officeName,
      String officeType,
      String status,
      String comment,
      StepReviewer reviewer,
      String decidedAt) {
    this.id = id;
    this.officeId = officeId;
    this.officeName = officeName;
    this.officeType = officeType;
    this.status = status;
    this.comment = comment;
    this.reviewer = reviewer;
    this.decidedAt = decidedAt;
  }

  public long getId() {
    return id;
  }

  public long getOfficeId() {
    return officeId;
  }

  public String getOfficeName() {
    return officeName;
  }

  public String getOfficeType() {
    return officeType;
  }

  public String getStatus() {
    return status;
  }

  public String getComment() {
    return comment;
  }

  public StepReviewer getReviewer() {
    return reviewer;
  }

  public String getDecidedAt() {
    return decidedAt;
  }
}
