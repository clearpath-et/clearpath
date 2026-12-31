package et.clearpath.service;

import java.util.Collection;

/**
 * Chooses the request status from the office steps on that request.
 * The registrar queue opens only when every office step is {@code APPROVED}.
 * Any pending or rejected step keeps the request in progress.
 */
public class ClearanceService {

  public static final int OFFICE_STEP_COUNT = 4;
  public static final String IN_PROGRESS = "IN_PROGRESS";
  public static final String READY_FOR_REGISTRAR = "READY_FOR_REGISTRAR";
  public static final String COMPLETED = "COMPLETED";
  public static final String CANCELLED = "CANCELLED";
  public static final String APPROVED = "APPROVED";

  /**
   * Returns the status the request should have after an approval, rejection, or re-check.
   * Completed and cancelled requests stay as they are.
   */
  public String nextRequestStatus(String currentStatus, Collection<String> stepStatuses) {
    if (COMPLETED.equals(currentStatus) || CANCELLED.equals(currentStatus)) {
      return currentStatus;
    }
    if (allOfficesApproved(stepStatuses)) {
      return READY_FOR_REGISTRAR;
    }
    return IN_PROGRESS;
  }

  public boolean allFourOfficesApproved(Collection<String> stepStatuses) {
    return allOfficesApproved(stepStatuses);
  }

  public boolean allOfficesApproved(Collection<String> stepStatuses) {
    if (stepStatuses == null || stepStatuses.size() < OFFICE_STEP_COUNT) {
      return false;
    }
    for (String status : stepStatuses) {
      if (!APPROVED.equals(status)) {
        return false;
      }
    }
    return true;
  }
}
