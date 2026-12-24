export type QueueStatus = "PENDING" | "APPROVED" | "REJECTED" | "ALL";
export type QueueStepStatus = Exclude<QueueStatus, "ALL">;

export type OfficeQueueEntry = {
  stepId: number;
  requestId: number;
  studentName: string;
  universityId: string;
  departmentName: string | null;
  officeName: string;
  officeType: string;
  requestType: string;
  academicYear: string;
  status: QueueStepStatus;
  comment: string | null;
  submittedAt: string | null;
};

export type OfficeQueueResult =
  | { ok: true; entries: OfficeQueueEntry[] }
  | { ok: false; message: string };

export async function loadOfficeQueue(
  search: string,
  status: QueueStatus,
): Promise<OfficeQueueResult> {
  const params = new URLSearchParams({ search, status });
  try {
    const response = await fetch(`/api/office/queue?${params.toString()}`, {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await safeReadJson(response);
    if (response.ok && isSuccessEnvelope(body) && Array.isArray(body.data)) {
      const entries: OfficeQueueEntry[] = [];
      for (const item of body.data) {
        const entry = readOfficeQueueEntry(item);
        if (!entry) {
          return { ok: false, message: "Could not read the office queue. Try again." };
        }
        entries.push(entry);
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

export function readOfficeQueueEntry(value: unknown): OfficeQueueEntry | null {
  const data = asRecord(value);
  if (!data) return null;
  if (typeof data.stepId !== "number" || typeof data.requestId !== "number") return null;
  if (typeof data.studentName !== "string" || typeof data.universityId !== "string") return null;
  if (typeof data.officeName !== "string" || typeof data.officeType !== "string") return null;
  if (typeof data.requestType !== "string" || typeof data.academicYear !== "string") return null;
  if (
    data.status !== "PENDING" &&
    data.status !== "APPROVED" &&
    data.status !== "REJECTED"
  ) {
    return null;
  }
  if (data.departmentName !== null && data.departmentName !== undefined &&
      typeof data.departmentName !== "string") return null;
  if (data.comment !== null && data.comment !== undefined && typeof data.comment !== "string") {
    return null;
  }
  if (data.submittedAt !== null && data.submittedAt !== undefined &&
      typeof data.submittedAt !== "string") return null;

  return {
    stepId: data.stepId,
    requestId: data.requestId,
    studentName: data.studentName,
    universityId: data.universityId,
    departmentName: typeof data.departmentName === "string" ? data.departmentName : null,
    officeName: data.officeName,
    officeType: data.officeType,
    requestType: data.requestType,
    academicYear: data.academicYear,
    status: data.status,
    comment: typeof data.comment === "string" ? data.comment : null,
    submittedAt: typeof data.submittedAt === "string" ? data.submittedAt : null,
  };
}

function queueErrorMessage(status: number, body: unknown): string {
  const envelope = asRecord(body);
  const raw = firstString(envelope?.error, envelope?.message);
  if (raw) return raw;
  if (status === 401) return "Sign in to continue.";
  if (status === 403) return "Only office staff and department heads can view an office queue.";
  return "Could not load the office queue. Try again.";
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
