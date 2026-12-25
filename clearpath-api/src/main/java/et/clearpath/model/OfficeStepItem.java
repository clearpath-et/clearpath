package et.clearpath.model;

/**
 * One clearance step row returned by {@code GET /api/office/steps}.
 * Private student and reviewer fields (email, phone, password hash) are never included.
 */
public final class OfficeStepItem {

  private final long id;
  private final long requestId;
  private final String studentName;
  private final String universityId;
  private final String departmentName;
  private final String requestType;
  private final String academicYear;
  private final String requestStatus;
  private final String submittedAt;
  private final long officeId;
  private final String officeName;
  private final String officeType;
  private final String status;
  private final String comment;
  private final StepReviewer reviewer;
  private final String decidedAt;

  public OfficeStepItem(
      long id,
      long requestId,
      String studentName,
      String universityId,
      String departmentName,
      String requestType,
      String academicYear,
      String requestStatus,
      String submittedAt,
      long officeId,
      String officeName,
      String officeType,
      String status,
      String comment,
      StepReviewer reviewer,
      String decidedAt) {
    this.id = id;
    this.requestId = requestId;
    this.studentName = studentName;
    this.universityId = universityId;
    this.departmentName = departmentName;
    this.requestType = requestType;
    this.academicYear = academicYear;
    this.requestStatus = requestStatus;
    this.submittedAt = submittedAt;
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

  public long getRequestId() {
    return requestId;
  }

  public String getStudentName() {
    return studentName;
  }

  public String getUniversityId() {
    return universityId;
  }

  public String getDepartmentName() {
    return departmentName;
  }

  public String getRequestType() {
    return requestType;
  }

  public String getAcademicYear() {
    return academicYear;
  }

  public String getRequestStatus() {
    return requestStatus;
  }

  public String getSubmittedAt() {
    return submittedAt;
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
