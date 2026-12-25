package et.clearpath.model;

/**
 * Body for {@code POST /api/steps/{id}/approve} and {@code POST /api/steps/{id}/reject}.
 * Approve accepts an optional {@code comment}. Reject requires {@code reason} or {@code comment}.
 */
public final class StepDecisionRequest {

  private String comment;
  private String reason;

  public String getComment() {
    return comment;
  }

  public String getReason() {
    return reason;
  }
}
