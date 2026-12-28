package et.clearpath.model;

/**
 * Full certificate details joined with request, student, and issuer info for PDF generation.
 */
public final class Certificate {

  private final long id;
  private final long requestId;
  private final long studentId;
  private final String studentName;
  private final String universityId;
  private final String departmentName;
  private final String requestType;
  private final String academicYear;
  private final String requestStatus;
  private final String verificationCode;
  private final String filePath;
  private final long issuedBy;
  private final String issuerName;
  private final String issuedAt;

  public Certificate(
      long id,
      long requestId,
      long studentId,
      String studentName,
      String universityId,
      String departmentName,
      String requestType,
      String academicYear,
      String requestStatus,
      String verificationCode,
      String filePath,
      long issuedBy,
      String issuerName,
      String issuedAt) {
    this.id = id;
    this.requestId = requestId;
    this.studentId = studentId;
    this.studentName = studentName;
    this.universityId = universityId;
    this.departmentName = departmentName;
    this.requestType = requestType;
    this.academicYear = academicYear;
    this.requestStatus = requestStatus;
    this.verificationCode = verificationCode;
    this.filePath = filePath;
    this.issuedBy = issuedBy;
    this.issuerName = issuerName;
    this.issuedAt = issuedAt;
  }

  public long getId() {
    return id;
  }

  public long getRequestId() {
    return requestId;
  }

  public long getStudentId() {
    return studentId;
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

  public String getVerificationCode() {
    return verificationCode;
  }

  public String getFilePath() {
    return filePath;
  }

  public long getIssuedBy() {
    return issuedBy;
  }

  public String getIssuerName() {
    return issuerName;
  }

  public String getIssuedAt() {
    return issuedAt;
  }
}
