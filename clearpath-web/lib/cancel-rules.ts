import type { ClearanceRequestView } from "./request";

const ACTIVE_CANCEL_STATUSES = new Set(["SUBMITTED", "IN_PROGRESS"]);

export function canCancelRequest(
  request: Pick<ClearanceRequestView, "status" | "steps">,
): boolean {
  if (!ACTIVE_CANCEL_STATUSES.has(request.status) || request.steps.length === 0) {
    return false;
  }
  return request.steps.every((step) => step.status === "PENDING");
}
