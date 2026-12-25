package et.clearpath.model;

/**
 * Response returned after an office approves or rejects a clearance step.
 */
public final class StepDecisionResult {

  private final long requestId;
  private final String requestStatus;
  private final ClearanceStep step;

  public StepDecisionResult(long requestId, String requestStatus, ClearanceStep step) {
    this.requestId = requestId;
    this.requestStatus = requestStatus;
    this.step = step;
  }

  public long getRequestId() {
    return requestId;
  }

  public String getRequestStatus() {
    return requestStatus;
  }

  public ClearanceStep getStep() {
    return step;
  }
}
