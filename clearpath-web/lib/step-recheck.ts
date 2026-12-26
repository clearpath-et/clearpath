import type { ClearanceRequestView } from "./request";

export type RecheckedStep = {
  requestId: number;
  requestStatus: string;
  stepId: number;
  status: string;
  comment: string | null;
  decidedAt: string | null;
  reviewerName: string | null;
};

export type RecheckResult =
  | { ok: true; recheck: RecheckedStep }
  | { ok: false; status?: number; message: string };

const ACTIVE_REQUEST_STATUSES = new Set(["SUBMITTED", "IN_PROGRESS", "READY_FOR_REGISTRAR"]);

export function canRequestRecheck(requestStatus: string, stepStatus: string): boolean {
  return stepStatus === "REJECTED" && ACTIVE_REQUEST_STATUSES.has(requestStatus);
}

export function applyRecheckToRequest(
  request: ClearanceRequestView,
  recheck: RecheckedStep,
): ClearanceRequestView {
  return {
    ...request,
    status: recheck.requestStatus,
    steps: request.steps.map((step) =>
      step.id === recheck.stepId
        ? {
            ...step,
            status: recheck.status,
            comment: recheck.comment,
            decidedAt: recheck.decidedAt,
            reviewerName: recheck.reviewerName,
          }
        : step,
    ),
  };
}

export async function requestStepRecheck(
  stepId: number,
  fetchImpl: typeof fetch = fetch,
): Promise<RecheckResult> {
  try {
    const response = await fetchImpl(`/api/steps/${stepId}/recheck`, {
      method: "POST",
      credentials: "include",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await safeReadJson(response);
    if (response.ok) {
      const parsed = readRecheckResponse(body);
      if (parsed) {
        return { ok: true, recheck: parsed };
      }
      return {
        ok: false,
        message: "Your re-check was sent, but the reply could not be read. Refresh to check.",
      };
    }
    return {
      ok: false,
      status: response.status,
      message: recheckErrorMessage(response.status, body),
    };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

export function readRecheckResponse(value: unknown): RecheckedStep | null {
  const envelope = asRecord(value);
  if (!envelope || envelope.success !== true) return null;
  const data = asRecord(envelope.data);
  if (!data) return null;
  const step = asRecord(data.step);
  if (!step) return null;
  if (typeof data.requestId !== "number" || typeof data.requestStatus !== "string") return null;
  if (typeof step.id !== "number" || typeof step.status !== "string") return null;
  return {
    requestId: data.requestId,
    requestStatus: data.requestStatus,
    stepId: step.id,
    status: step.status,
    comment: typeof step.comment === "string" ? step.comment : null,
    decidedAt: typeof step.decidedAt === "string" ? step.decidedAt : null,
    reviewerName: readReviewerName(step.reviewer),
  };
}

function recheckErrorMessage(status: number, body: unknown): string {
  const envelope = asRecord(body);
  const raw = firstString(envelope?.error, envelope?.message);
  if (raw) return raw;
  if (status === 401) return "Sign in again to request a re-check.";
  if (status === 403) return "You can only request a re-check on your own clearance request.";
  if (status === 404) return "That clearance step was not found.";
  if (status === 409) return "Only a rejected step on an active request can be sent for a re-check.";
  return "Could not request a re-check. Try again.";
}

function readReviewerName(value: unknown): string | null {
  const reviewer = asRecord(value);
  if (!reviewer || typeof reviewer.name !== "string") return null;
  const trimmed = reviewer.name.trim();
  return trimmed.length > 0 ? trimmed : null;
}

function asRecord(value: unknown): Record<string, unknown> | null {
  if (typeof value !== "object" || value === null || Array.isArray(value)) return null;
  return value as Record<string, unknown>;
}

function firstString(...values: unknown[]): string | null {
  for (const value of values) {
    if (typeof value === "string" && value.trim().length > 0) return value.trim();
  }
  return null;
}

async function safeReadJson(response: Response): Promise<unknown> {
  try {
    return await response.json();
  } catch {
    return null;
  }
}
