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
};

export type ClearanceRequestView = {
  id: number;
  type: string;
  academicYear: string;
  status: string;
  submittedAt: string | null;
  steps: ClearanceStepView[];
};

export type SubmitOutcome =
  | { ok: true; request: ClearanceRequestView }
  | { ok: false; fieldErrors: RequestFieldErrors; message: string; duplicate: boolean };

const DRAFT_KEY = "clearpath.request.draft";
const LAST_KEY_PREFIX = "clearpath.request.last.";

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

export function readRequestDraft(): RequestFormValues | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(DRAFT_KEY);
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

export function saveRequestDraft(values: RequestFormValues): void {
  if (typeof window === "undefined") return;
  window.localStorage.setItem(DRAFT_KEY, JSON.stringify(values));
}

export function clearRequestDraft(): void {
  if (typeof window === "undefined") return;
  window.localStorage.removeItem(DRAFT_KEY);
}

export function saveLastRequest(userId: number, request: ClearanceRequestView): void {
  if (typeof window === "undefined") return;
  window.localStorage.setItem(`${LAST_KEY_PREFIX}${userId}`, JSON.stringify(request));
}

export function readLastRequestJson(userId: number): string {
  if (typeof window === "undefined") return "";
  return window.localStorage.getItem(`${LAST_KEY_PREFIX}${userId}`) ?? "";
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
    });
  }

  return {
    id: data.id,
    type: data.type,
    academicYear: data.academicYear,
    status: data.status,
    submittedAt: typeof data.submittedAt === "string" ? data.submittedAt : null,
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
