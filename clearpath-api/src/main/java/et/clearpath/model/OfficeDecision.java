package et.clearpath.model;

/**
 * One earlier decision this office made for a student.
 */
public final class OfficeDecision {

  private final long requestId;
  private final String academicYear;
  private final String requestType;
  private final String status;
  private final String comment;
  private final String decidedAt;
  private final String reviewerName;

  public OfficeDecision(
      long requestId,
      String academicYear,
      String requestType,
      String status,
      String comment,
      String decidedAt,
      String reviewerName) {
    this.requestId = requestId;
    this.academicYear = academicYear;
    this.requestType = requestType;
    this.status = status;
    this.comment = comment;
    this.decidedAt = decidedAt;
    this.reviewerName = reviewerName;
  }

  public long getRequestId() {
    return requestId;
  }

  public String getAcademicYear() {
    return academicYear;
  }

  public String getRequestType() {
    return requestType;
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

  public String getReviewerName() {
    return reviewerName;
  }
}
