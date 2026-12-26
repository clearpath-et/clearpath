import type { OfficeQueueEntry, QueueStatus, QueueStepStatus } from "./office-queue";

export const MAX_DECISION_NOTE_LENGTH = 500;

export type StepDecisionMode = "approve" | "reject";

export type StepDecisionPayload = {
  requestId: number;
  requestStatus: string;
  stepId: number;
  status: QueueStepStatus;
  comment: string | null;
};

export type StepDecisionResult =
  | { ok: true; decision: StepDecisionPayload }
  | { ok: false; message: string; status?: number };

export type NoteValidation =
  | { ok: true; value: string | null }
  | { ok: false; message: string };

export const REJECT_REASON_REQUIRED = "Enter a reason before rejecting this step.";
export const NOTE_TOO_LONG = "Keep this note to 500 characters or fewer.";

export const QUICK_REJECT_REASONS = [
  "Unreturned item",
  "Unpaid balance",
  "Missing clearance form",
] as const;

export function validateDecisionNote(mode: StepDecisionMode, raw: string): NoteValidation {
  const trimmed = raw.trim();
  if (mode === "reject" && trimmed.length === 0) {
    return { ok: false, message: REJECT_REASON_REQUIRED };
  }
  if (trimmed.length > MAX_DECISION_NOTE_LENGTH) {
    return { ok: false, message: NOTE_TOO_LONG };
  }
  return { ok: true, value: trimmed.length === 0 ? null : trimmed };
}

export function canSubmitDecision(
  mode: StepDecisionMode,
  raw: string,
  submitting: boolean,
): boolean {
  if (submitting) return false;
  return validateDecisionNote(mode, raw).ok;
}

export function applyDecisionToQueue(
  entries: OfficeQueueEntry[],
  activeStatus: QueueStatus,
  decision: StepDecisionPayload,
): OfficeQueueEntry[] {
  if (activeStatus !== "ALL" && activeStatus !== decision.status) {
    return entries.filter((entry) => entry.stepId !== decision.stepId);
  }
  return entries.map((entry) =>
    entry.stepId === decision.stepId
      ? { ...entry, status: decision.status, comment: decision.comment }
      : entry,
  );
}

export async function submitStepDecision(
  stepId: number,
  mode: StepDecisionMode,
  rawNote: string,
  fetchImpl: typeof fetch = fetch,
): Promise<StepDecisionResult> {
  const validation = validateDecisionNote(mode, rawNote);
  if (!validation.ok) {
    return { ok: false, message: validation.message };
  }

  const body =
    mode === "reject"
      ? { reason: validation.value }
      : validation.value === null
        ? {}
        : { comment: validation.value };

  try {
    const response = await fetchImpl(`/api/steps/${stepId}/${mode}`, {
      method: "POST",
      credentials: "include",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify(body),
    });
    const json: unknown = await safeReadJson(response);
    if (response.ok) {
      const parsed = readDecisionResponse(json);
      if (parsed) {
        return { ok: true, decision: parsed };
      }
      return { ok: false, message: "Could not read the saved decision. Refresh and check the queue." };
    }
    return {
      ok: false,
      status: response.status,
      message: decisionErrorMessage(response.status, json),
    };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

export function readDecisionResponse(value: unknown): StepDecisionPayload | null {
  const envelope = asRecord(value);
  if (!envelope || envelope.success !== true) return null;
  const data = asRecord(envelope.data);
  if (!data) return null;
  const step = asRecord(data.step);
  if (!step) return null;
  if (typeof data.requestId !== "number" || typeof data.requestStatus !== "string") return null;
  if (typeof step.id !== "number") return null;
  if (step.status !== "PENDING" && step.status !== "APPROVED" && step.status !== "REJECTED") {
    return null;
  }
  if (step.comment !== null && step.comment !== undefined && typeof step.comment !== "string") {
    return null;
  }
  return {
    requestId: data.requestId,
    requestStatus: data.requestStatus,
    stepId: step.id,
    status: step.status,
    comment: typeof step.comment === "string" ? step.comment : null,
  };
}

function decisionErrorMessage(status: number, body: unknown): string {
  const envelope = asRecord(body);
  const raw = firstString(envelope?.error, envelope?.message);
  if (raw) return raw;
  if (status === 400) return "Check your note and try again.";
  if (status === 401) return "Your session expired. Sign in again to continue.";
  if (status === 403) return "You cannot decide steps for another office.";
  if (status === 404) return "That clearance step could not be found.";
  if (status === 409) return "This step was already updated. Refresh the queue to see the latest status.";
  return "Could not save your decision. Try again.";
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
