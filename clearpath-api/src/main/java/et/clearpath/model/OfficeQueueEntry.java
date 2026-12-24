package et.clearpath.model;

/**
 * One clearance step in a staff member's queue.
 */
public final class OfficeQueueEntry {

  private final long stepId;
  private final long requestId;
  private final String studentName;
  private final String universityId;
  private final String departmentName;
  private final String officeName;
  private final String officeType;
  private final String requestType;
  private final String academicYear;
  private final String status;
  private final String comment;
  private final String submittedAt;

  public OfficeQueueEntry(
      long stepId,
      long requestId,
      String studentName,
      String universityId,
      String departmentName,
      String officeName,
      String officeType,
      String requestType,
      String academicYear,
      String status,
      String comment,
      String submittedAt) {
    this.stepId = stepId;
    this.requestId = requestId;
    this.studentName = studentName;
    this.universityId = universityId;
    this.departmentName = departmentName;
    this.officeName = officeName;
    this.officeType = officeType;
    this.requestType = requestType;
    this.academicYear = academicYear;
    this.status = status;
    this.comment = comment;
    this.submittedAt = submittedAt;
  }

  public long getStepId() {
    return stepId;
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

  public String getOfficeName() {
    return officeName;
  }

  public String getOfficeType() {
    return officeType;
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

  public String getComment() {
    return comment;
  }

  public String getSubmittedAt() {
    return submittedAt;
  }
}
