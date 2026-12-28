package et.clearpath.model;

import java.util.List;

/**
 * Clearance request details shown on the student tracker page.
 */
public final class ClearanceRequestDetail {

  private final long id;
  private final long studentId;
  private final String studentName;
  private final String universityId;
  private final String type;
  private final String academicYear;
  private final String status;
  private final String submittedAt;
  private final String completedAt;
  private final List<ClearanceStepItem> steps;
  private final CertificateSummary certificate;

  public ClearanceRequestDetail(
      long id,
      long studentId,
      String studentName,
      String universityId,
      String type,
      String academicYear,
      String status,
      String submittedAt,
      String completedAt,
      List<ClearanceStepItem> steps,
      CertificateSummary certificate) {
    this.id = id;
    this.studentId = studentId;
    this.studentName = studentName;
    this.universityId = universityId;
    this.type = type;
    this.academicYear = academicYear;
    this.status = status;
    this.submittedAt = submittedAt;
    this.completedAt = completedAt;
    this.steps = List.copyOf(steps);
    this.certificate = certificate;
  }

  public long getId() {
    return id;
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

  public String getCompletedAt() {
    return completedAt;
  }

  public List<ClearanceStepItem> getSteps() {
    return steps;
  }

  public CertificateSummary getCertificate() {
    return certificate;
  }
}
