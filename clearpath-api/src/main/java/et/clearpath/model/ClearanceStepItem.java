package et.clearpath.model;

/**
 * One office approval step inside a clearance request.
 */
public final class ClearanceStepItem {

  private final long id;
  private final long officeId;
  private final String officeName;
  private final String officeType;
  private final String status;
  private final String comment;
  private final String decidedAt;

  public ClearanceStepItem(
      long id,
      long officeId,
      String officeName,
      String officeType,
      String status,
      String comment,
      String decidedAt) {
    this.id = id;
    this.officeId = officeId;
    this.officeName = officeName;
    this.officeType = officeType;
    this.status = status;
    this.comment = comment;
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

  public String getDecidedAt() {
    return decidedAt;
  }
}
