import { z } from "zod";

export const REQUEST_TYPES = [
  {
    value: "semester-end",
    label: "Semester end",
    help: "Use this when the semester is closing and each office must sign you off.",
  },
  {
    value: "graduation",
    label: "Graduation",
    help: "Use this when you are finishing your program and need a final clearance.",
  },
  {
    value: "withdrawal",
    label: "Withdrawal",
    help: "Use this when you are leaving the university before you finish.",
  },
] as const;

export type RequestType = (typeof REQUEST_TYPES)[number]["value"];

export const requestSchema = z.object({
  type: z.enum(["semester-end", "graduation", "withdrawal"], {
    error: "Choose semester-end, graduation, or withdrawal.",
  }),
  academicYear: z
    .string()
    .trim()
    .regex(/^20\d{2}$/, "Enter the academic year as four digits, like 2026."),
});

export type RequestFormValues = {
  type: RequestType | "";
  academicYear: string;
};

export type RequestFieldName = keyof RequestFormValues;
export type RequestFieldErrors = Partial<Record<RequestFieldName, string>>;

export type ClearanceStepView = {
  id: number;
  officeName: string;
  officeType: string;
  status: string;
  comment: string | null;
  decidedAt: string | null;
  reviewerName: string | null;
};

export type ClearanceRequestView = {
  id: number;
  type: string;
  academicYear: string;
  status: string;
  submittedAt: string | null;
  verificationCode: string | null;
  steps: ClearanceStepView[];
};

export type SubmitOutcome =
  | { ok: true; request: ClearanceRequestView }
  | { ok: false; fieldErrors: RequestFieldErrors; message: string; duplicate: boolean };

const DRAFT_KEY_PREFIX = "clearpath.request.draft.";
const LEGACY_DRAFT_KEY = "clearpath.request.draft";
const LAST_KEY_PREFIX = "clearpath.request.last.";
const ACTIVE_STATUSES = new Set([
  "DRAFT",
  "SUBMITTED",
  "IN_PROGRESS",
  "READY_FOR_REGISTRAR",
]);

export function defaultAcademicYear(now = new Date()): string {
  return String(now.getFullYear());
}

export function validateRequestForm(
  values: RequestFormValues,
): { success: true; data: { type: RequestType; academicYear: string } } | {
  success: false;
  fieldErrors: RequestFieldErrors;
} {
  const result = requestSchema.safeParse(values);
  if (result.success) {
    return { success: true, data: result.data };
  }

  const fieldErrors: RequestFieldErrors = {};
  for (const issue of result.error.issues) {
    const field = issue.path[0];
    if (typeof field === "string" && !(field in fieldErrors)) {
      fieldErrors[field as RequestFieldName] = issue.message;
    }
  }
  if (!values.type && !fieldErrors.type) {
    fieldErrors.type = "Choose semester-end, graduation, or withdrawal.";
  }
  return { success: false, fieldErrors };
}

export function requestHref(id: number): string {
  return `/student/requests/${id}`;
}

export function isActiveRequestStatus(status: string): boolean {
  return ACTIVE_STATUSES.has(status);
}

export function findActiveRequestForYear(
  requests: ClearanceRequestView[],
  academicYear: string,
): ClearanceRequestView | null {
  return (
    requests.find(
      (request) =>
        request.academicYear === academicYear && isActiveRequestStatus(request.status),
    ) ?? null
  );
}

export function stepBadgeStatus(status: string): "pending" | "approved" | "rejected" {
  if (status === "APPROVED") return "approved";
  if (status === "REJECTED") return "rejected";
  return "pending";
}

export function requestBadgeStatus(status: string): "pending" | "approved" | "rejected" {
  if (status === "COMPLETED") return "approved";
  if (status === "REJECTED" || status === "CANCELLED") return "rejected";
  return "pending";
}

export function requestTypeLabel(type: string): string {
  return REQUEST_TYPES.find((option) => option.value === type)?.label ?? type;
}

export function formatRequestStatus(status: string): string {
  switch (status) {
    case "DRAFT":
      return "Draft";
    case "SUBMITTED":
      return "Submitted";
    case "IN_PROGRESS":
      return "In progress";
    case "READY_FOR_REGISTRAR":
      return "Ready for registrar";
    case "COMPLETED":
      return "Completed";
    case "REJECTED":
      return "Rejected";
    case "CANCELLED":
      return "Cancelled";
    default:
      return status;
  }
}

export function findCurrentRequest(requests: ClearanceRequestView[]): ClearanceRequestView | null {
  return requests.find((request) => isActiveRequestStatus(request.status)) ?? requests[0] ?? null;
}

export function formatSubmittedAt(value: string | null): string | null {
  if (!value) return null;
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleString(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  });
}

export function stepStatusLabel(status: string): string {
  const badge = stepBadgeStatus(status);
  if (badge === "approved") return "Approved";
  if (badge === "rejected") return "Rejected";
  return "Pending";
}

export function stepCommentText(step: ClearanceStepView): string {
  const comment = step.comment?.trim();
  if (comment) return comment;
  if (step.status === "REJECTED") return "No reason was given.";
  if (step.status === "APPROVED") return "Approved with no extra comment.";
  return "Waiting for this office.";
}

export function stepDateText(step: ClearanceStepView, submittedAt: string | null): string {
  const decided = formatSubmittedAt(step.decidedAt);
  if (decided) return decided;
  const submitted = formatSubmittedAt(submittedAt);
  if (submitted) return `Submitted ${submitted}`;
  return "Not decided yet";
}

export function trackerHeadline(request: ClearanceRequestView): string {
  const blocked = request.steps.find((step) => step.status === "REJECTED");
  if (blocked) return `${blocked.officeName} is blocking this request.`;
  const waiting = request.steps.find((step) => step.status === "PENDING");
  if (waiting) return `Waiting on ${waiting.officeName}.`;
  if (request.steps.length === 0) return "No office steps yet.";
  return "Every office has signed off.";
}

export function readRequestDraft(userId: number): RequestFormValues | null {
  if (typeof window === "undefined") return null;
  try {
    const raw =
      window.localStorage.getItem(draftKey(userId)) ??
      window.localStorage.getItem(LEGACY_DRAFT_KEY);
    if (!raw) return null;
    const parsed: unknown = JSON.parse(raw);
    if (typeof parsed !== "object" || parsed === null) return null;
    const draft = parsed as { type?: unknown; academicYear?: unknown };
    const type =
      draft.type === "semester-end" || draft.type === "graduation" || draft.type === "withdrawal"
        ? draft.type
        : "";
    const academicYear = typeof draft.academicYear === "string" ? draft.academicYear : "";
    return { type, academicYear };
  } catch {
    return null;
  }
}

export function saveRequestDraft(userId: number, values: RequestFormValues): void {
  if (typeof window === "undefined") return;
  window.localStorage.setItem(draftKey(userId), JSON.stringify(values));
  window.localStorage.removeItem(LEGACY_DRAFT_KEY);
}

export function clearRequestDraft(userId: number): void {
  if (typeof window === "undefined") return;
  window.localStorage.removeItem(draftKey(userId));
  window.localStorage.removeItem(LEGACY_DRAFT_KEY);
}

function draftKey(userId: number): string {
  return `${DRAFT_KEY_PREFIX}${userId}`;
}

export function saveLastRequest(userId: number, request: ClearanceRequestView): void {
  if (typeof window === "undefined") return;
  window.localStorage.setItem(`${LAST_KEY_PREFIX}${userId}`, JSON.stringify(request));
}

export function readLastRequestJson(userId: number): string {
  if (typeof window === "undefined") return "";
  return window.localStorage.getItem(`${LAST_KEY_PREFIX}${userId}`) ?? "";
}

export async function loadMyRequests(): Promise<
  { ok: true; requests: ClearanceRequestView[] } | { ok: false; message: string }
> {
  try {
    const response = await fetch("/api/requests/mine", {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await safeReadJson(response);
    if (response.ok && isSuccessEnvelope(body) && Array.isArray(body.data)) {
      const requests: ClearanceRequestView[] = [];
      for (const item of body.data) {
        const request = readClearanceRequest(item);
        if (!request) {
          return { ok: false, message: "Could not read your clearance requests. Try again." };
        }
        requests.push(request);
      }
      return { ok: true, requests };
    }
    return { ok: false, message: loadErrorMessage(response.status, body) };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

export async function loadRequest(
  id: string,
): Promise<{ ok: true; request: ClearanceRequestView } | { ok: false; message: string }> {
  try {
    const response = await fetch(`/api/requests/${encodeURIComponent(id)}`, {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await safeReadJson(response);
    if (response.ok && isSuccessEnvelope(body)) {
      const request = readClearanceRequest(body.data);
      if (!request) {
        return { ok: false, message: "Could not read this clearance request. Try again." };
      }
      return { ok: true, request };
    }
    return { ok: false, message: loadErrorMessage(response.status, body) };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

export async function submitClearanceRequest(values: {
  type: RequestType;
  academicYear: string;
}): Promise<SubmitOutcome> {
  try {
    const response = await fetch("/api/requests", {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify(values),
    });

    const body: unknown = await safeReadJson(response);
    if (response.ok && isSuccessEnvelope(body)) {
      const request = readClearanceRequest(body.data);
      if (!request) {
        return {
          ok: false,
          fieldErrors: {},
          message: "The request was saved, but the reply could not be read.",
          duplicate: false,
        };
      }
      return { ok: true, request };
    }

    return {
      ok: false,
      fieldErrors: {},
      message: submitErrorMessage(response.status, body),
      duplicate: response.status === 409,
    };
  } catch {
    return {
      ok: false,
      fieldErrors: {},
      message: "Could not reach the server. Check your connection and try again.",
      duplicate: false,
    };
  }
}

function loadErrorMessage(status: number, body: unknown): string {
  const envelope = asRecord(body);
  const raw = firstString(envelope?.error, envelope?.message);
  if (raw) return raw;
  if (status === 401) return "Sign in to continue.";
  if (status === 404) return "That clearance request was not found.";
  return "Could not load the clearance request. Try again.";
}

function submitErrorMessage(status: number, body: unknown): string {
  const envelope = asRecord(body);
  const raw = firstString(envelope?.error, envelope?.message);
  if (raw) return raw;
  if (status === 401) return "Sign in to continue.";
  if (status === 403) return "Only a student can submit a clearance request.";
  if (status === 409) return "You already have an active clearance request for this academic year.";
  return "Could not submit the clearance request. Try again.";
}

export function readClearanceRequest(value: unknown): ClearanceRequestView | null {
  const data = asRecord(value);
  if (!data) return null;
  if (typeof data.id !== "number" || typeof data.type !== "string") return null;
  if (typeof data.academicYear !== "string" || typeof data.status !== "string") return null;
  if (!Array.isArray(data.steps)) return null;

  const steps: ClearanceStepView[] = [];
  for (const item of data.steps) {
    const step = asRecord(item);
    if (!step || typeof step.id !== "number" || typeof step.officeName !== "string") return null;
    if (typeof step.officeType !== "string" || typeof step.status !== "string") return null;
    steps.push({
      id: step.id,
      officeName: step.officeName,
      officeType: step.officeType,
      status: step.status,
      comment: readNullableString(step.comment),
      decidedAt: readNullableString(step.decidedAt),
      reviewerName: readReviewerName(step.reviewer),
    });
  }

  return {
    id: data.id,
    type: data.type,
    academicYear: data.academicYear,
    status: data.status,
    submittedAt: typeof data.submittedAt === "string" ? data.submittedAt : null,
    verificationCode: readNullableString(data.verificationCode),
    steps,
  };
}

function isSuccessEnvelope(body: unknown): body is { success: true; data: unknown } {
  if (typeof body !== "object" || body === null) return false;
  return (body as { success?: unknown }).success === true;
}

function asRecord(value: unknown): Record<string, unknown> | null {
  if (typeof value !== "object" || value === null || Array.isArray(value)) return null;
  return value as Record<string, unknown>;
}

function readNullableString(value: unknown): string | null {
  if (value == null) return null;
  if (typeof value !== "string") return null;
  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed : null;
}

function readReviewerName(value: unknown): string | null {
  const reviewer = asRecord(value);
  if (!reviewer) return null;
  return readNullableString(reviewer.name);
}

function firstString(...values: unknown[]): string | null {
  for (const value of values) {
    if (typeof value === "string" && value.trim().length > 0) return value.trim();
  }
  return null;
}

export type CancelRequestOutcome =
  | { ok: true; request: ClearanceRequestView }
  | { ok: false; message: string; status?: number };

export function canCancelRequest(
  request: Pick<ClearanceRequestView, "status" | "steps">,
): boolean {
  if (
    request.status === "CANCELLED" ||
    request.status === "COMPLETED" ||
    request.status === "REJECTED"
  ) {
    return false;
  }
  if (request.steps.length === 0) return false;
  return request.steps.every((step) => step.status === "PENDING");
}

export async function cancelClearanceRequest(
  requestId: number,
  fetchImpl: typeof fetch = fetch,
): Promise<CancelRequestOutcome> {
  try {
    const response = await fetchImpl(`/api/requests/${encodeURIComponent(String(requestId))}/cancel`, {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await safeReadJson(response);
    if (response.ok && isSuccessEnvelope(body)) {
      const parsed = readClearanceRequest(body.data);
      if (parsed) {
        return { ok: true, request: parsed };
      }
      return {
        ok: false,
        message: "The server returned an unexpected response while cancelling.",
        status: response.status,
      };
    }
    return {
      ok: false,
      message: cancelErrorMessage(response.status, body),
      status: response.status,
    };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

function cancelErrorMessage(status: number, body: unknown): string {
  const envelope = asRecord(body);
  const raw = firstString(envelope?.error, envelope?.message);
  if (raw) return raw;
  if (status === 401) return "Sign in to continue.";
  if (status === 403) return "Only the student who submitted this request can cancel it.";
  if (status === 404) return "That clearance request was not found.";
  if (status === 409) return "You can cancel only while every office step is still pending.";
  return "Could not cancel the clearance request. Try again.";
}

async function safeReadJson(response: Response): Promise<unknown> {
  try {
    return await response.json();
  } catch {
    return null;
  }
}
