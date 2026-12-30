export type RegistrarQueueStatus = "READY_FOR_REGISTRAR" | "COMPLETED" | "ALL";
export type RegistrarRequestState = Exclude<RegistrarQueueStatus, "ALL">;

export const MAX_FINALIZE_NOTE_LENGTH = 500;
export const FINALIZE_NOTE_TOO_LONG = "Keep this note to 500 characters or fewer.";

export type RegistrarQueueItem = {
  requestId: number;
  studentName: string;
  universityId: string;
  departmentName: string | null;
  requestType: string;
  academicYear: string;
  status: RegistrarRequestState;
  submittedAt: string | null;
  completedAt: string | null;
  approvedSteps: number;
  totalSteps: number;
  verificationCode: string | null;
  issuedAt: string | null;
};

export type FinalizeResult = {
  requestId: number;
  status: "COMPLETED";
  completedAt: string | null;
  verificationCode: string;
  issuedAt: string | null;
};

export type RegistrarQueueResponse =
  | { ok: true; entries: RegistrarQueueItem[] }
  | { ok: false; message: string };

export type FinalizeOutcome =
  | { ok: true; result: FinalizeResult }
  | { ok: false; message: string; status?: number };

export type NoteValidation =
  | { ok: true; value: string | null }
  | { ok: false; message: string };

export function isRegistrarQueueStatus(value: string): value is RegistrarQueueStatus {
  return value === "READY_FOR_REGISTRAR" || value === "COMPLETED" || value === "ALL";
}

export function validateFinalizeNote(raw: string): NoteValidation {
  const trimmed = raw.trim();
  if (trimmed.length > MAX_FINALIZE_NOTE_LENGTH) {
    return { ok: false, message: FINALIZE_NOTE_TOO_LONG };
  }
  return { ok: true, value: trimmed.length === 0 ? null : trimmed };
}

export function applyFinalizeToQueue(
  entries: RegistrarQueueItem[],
  activeStatus: RegistrarQueueStatus,
  finalized: FinalizeResult,
): RegistrarQueueItem[] {
  if (activeStatus === "READY_FOR_REGISTRAR") {
    return entries.filter((entry) => entry.requestId !== finalized.requestId);
  }
  return entries.map((entry) =>
    entry.requestId === finalized.requestId
      ? {
          ...entry,
          status: finalized.status,
          completedAt: finalized.completedAt,
          verificationCode: finalized.verificationCode,
          issuedAt: finalized.issuedAt,
        }
      : entry,
  );
}

export function isReadyForFinalApproval(item: RegistrarQueueItem): boolean {
  return (
    item.status === "READY_FOR_REGISTRAR" &&
    item.totalSteps >= 4 &&
    item.approvedSteps === item.totalSteps
  );
}

export function readyRegistrarQueue(entries: RegistrarQueueItem[]): RegistrarQueueItem[] {
  return entries.filter(isReadyForFinalApproval);
}

export function removeReadyRequest(
  entries: RegistrarQueueItem[],
  requestId: number,
): RegistrarQueueItem[] {
  return entries.filter((entry) => entry.requestId !== requestId);
}

export async function loadReadyRegistrarQueue(
  fetchImpl: typeof fetch = fetch,
): Promise<RegistrarQueueResponse> {
  const result = await loadRegistrarRequests("", "READY_FOR_REGISTRAR", fetchImpl);
  if (!result.ok) return result;
  return { ok: true, entries: readyRegistrarQueue(result.entries) };
}

export async function loadRegistrarRequests(
  search: string,
  status: RegistrarQueueStatus,
  fetchImpl: typeof fetch = fetch,
): Promise<RegistrarQueueResponse> {
  const params = new URLSearchParams({ search, status });
  try {
    const response = await fetchImpl(`/api/registrar/requests?${params.toString()}`, {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await safeReadJson(response);
    if (response.ok && isSuccessEnvelope(body) && Array.isArray(body.data)) {
      const entries: RegistrarQueueItem[] = [];
      for (const item of body.data) {
        const parsed = readRegistrarQueueItem(item);
        if (!parsed) {
          return { ok: false, message: "Could not read the registrar queue. Try again." };
        }
        entries.push(parsed);
      }
      return { ok: true, entries };
    }
    return { ok: false, message: queueErrorMessage(response.status, body) };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

export async function finalizeClearanceRequest(
  requestId: number,
  rawNote: string,
  fetchImpl: typeof fetch = fetch,
): Promise<FinalizeOutcome> {
  const validation = validateFinalizeNote(rawNote);
  if (!validation.ok) {
    return { ok: false, message: validation.message };
  }

  const body = validation.value === null ? {} : { note: validation.value };

  try {
    const response = await fetchImpl(`/api/requests/${requestId}/finalize`, {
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
      const parsed = readFinalizeResult(json);
      if (parsed) {
        return { ok: true, result: parsed };
      }
      return {
        ok: false,
        message: "The approval saved, but the certificate details could not be read. Refresh the queue.",
      };
    }
    return {
      ok: false,
      status: response.status,
      message: finalizeErrorMessage(response.status, json),
    };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

export function readRegistrarQueueItem(value: unknown): RegistrarQueueItem | null {
  const data = asRecord(value);
  if (!data) return null;
  if (typeof data.requestId !== "number") return null;
  if (typeof data.studentName !== "string" || typeof data.universityId !== "string") return null;
  if (typeof data.requestType !== "string" || typeof data.academicYear !== "string") return null;
  if (data.status !== "READY_FOR_REGISTRAR" && data.status !== "COMPLETED") return null;
  if (typeof data.approvedSteps !== "number" || typeof data.totalSteps !== "number") return null;

  return {
    requestId: data.requestId,
    studentName: data.studentName,
    universityId: data.universityId,
    departmentName: readNullableString(data.departmentName),
    requestType: data.requestType,
    academicYear: data.academicYear,
    status: data.status,
    submittedAt: readNullableString(data.submittedAt),
    completedAt: readNullableString(data.completedAt),
    approvedSteps: data.approvedSteps,
    totalSteps: data.totalSteps,
    verificationCode: readNullableString(data.verificationCode),
    issuedAt: readNullableString(data.issuedAt),
  };
}

export function readFinalizeResult(value: unknown): FinalizeResult | null {
  const envelope = asRecord(value);
  if (!envelope || envelope.success !== true) return null;
  const data = asRecord(envelope.data);
  if (!data) return null;
  if (typeof data.requestId !== "number") return null;
  if (data.status !== "COMPLETED") return null;
  if (typeof data.verificationCode !== "string" || data.verificationCode.trim().length === 0) {
    return null;
  }

  return {
    requestId: data.requestId,
    status: "COMPLETED",
    completedAt: readNullableString(data.completedAt),
    verificationCode: data.verificationCode.trim(),
    issuedAt: readNullableString(data.issuedAt),
  };
}

function queueErrorMessage(status: number, body: unknown): string {
  const envelope = asRecord(body);
  const raw = firstString(envelope?.error, envelope?.message);
  if (raw) return raw;
  if (status === 401) return "Sign in to continue.";
  if (status === 403) return "Only the registrar can view this queue.";
  return "Could not load the registrar queue. Try again.";
}

function finalizeErrorMessage(status: number, body: unknown): string {
  const envelope = asRecord(body);
  const raw = firstString(envelope?.error, envelope?.message);
  if (raw) return raw;
  if (status === 400) return "Check your note and try again.";
  if (status === 401) return "Your session expired. Sign in again to continue.";
  if (status === 403) return "Only the registrar can give final approval.";
  if (status === 404) return "That clearance request could not be found.";
  if (status === 409) return "This clearance request cannot be finalized right now. Refresh the queue.";
  return "Could not finalize the clearance request. Try again.";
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
  if (value == null || typeof value !== "string") return null;
  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed : null;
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
