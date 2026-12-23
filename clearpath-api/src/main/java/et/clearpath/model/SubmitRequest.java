package et.clearpath.model;

/**
 * Body for {@code POST /api/requests}.
 */
public final class SubmitRequest {

  private String type;
  private String academicYear;

  public String getType() {
    return type;
  }

  public String getAcademicYear() {
    return academicYear;
  }
}
