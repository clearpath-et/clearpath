package et.clearpath.model;

/**
 * One clearance request visible in the registrar's queue.
 */
public final class RegistrarQueueItem {

  private final long requestId;
  private final String studentName;
  private final String universityId;
  private final String departmentName;
  private final String requestType;
  private final String academicYear;
  private final String status;
  private final String submittedAt;
  private final String completedAt;
  private final int approvedSteps;
  private final int totalSteps;
  private final String verificationCode;
  private final String issuedAt;

  public RegistrarQueueItem(
      long requestId,
      String studentName,
      String universityId,
      String departmentName,
      String requestType,
      String academicYear,
      String status,
      String submittedAt,
      String completedAt,
      int approvedSteps,
      int totalSteps,
      String verificationCode,
      String issuedAt) {
    this.requestId = requestId;
    this.studentName = studentName;
    this.universityId = universityId;
    this.departmentName = departmentName;
    this.requestType = requestType;
    this.academicYear = academicYear;
    this.status = status;
    this.submittedAt = submittedAt;
    this.completedAt = completedAt;
    this.approvedSteps = approvedSteps;
    this.totalSteps = totalSteps;
    this.verificationCode = verificationCode;
    this.issuedAt = issuedAt;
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

  public String getStatus() {
    return status;
  }

  public String getSubmittedAt() {
    return submittedAt;
  }

  public String getCompletedAt() {
    return completedAt;
  }

  public int getApprovedSteps() {
    return approvedSteps;
  }

  public int getTotalSteps() {
    return totalSteps;
  }

  public String getVerificationCode() {
    return verificationCode;
  }

  public String getIssuedAt() {
    return issuedAt;
  }
}
