package et.clearpath.model;

import java.util.List;

/**
 * A student's earlier decisions for the signed-in staff member's office.
 */
public final class OfficeHistory {

  private final String studentName;
  private final String universityId;
  private final String officeName;
  private final List<OfficeDecision> decisions;

  public OfficeHistory(
      String studentName,
      String universityId,
      String officeName,
      List<OfficeDecision> decisions) {
    this.studentName = studentName;
    this.universityId = universityId;
    this.officeName = officeName;
    this.decisions = decisions;
  }

  public String getStudentName() {
    return studentName;
  }

  public String getUniversityId() {
    return universityId;
  }

  public String getOfficeName() {
    return officeName;
  }

  public List<OfficeDecision> getDecisions() {
    return decisions;
  }
}
