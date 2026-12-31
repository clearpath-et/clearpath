export type OfficeHistoryDecision = {
  requestId: number;
  academicYear: string;
  requestType: string;
  status: "APPROVED" | "REJECTED";
  comment: string | null;
  decidedAt: string | null;
  reviewerName: string | null;
};

export type OfficeHistory = {
  studentName: string;
  universityId: string;
  officeName: string;
  decisions: OfficeHistoryDecision[];
};

export type OfficeHistoryResult =
  | { ok: true; history: OfficeHistory }
  | { ok: false; message: string };

export function officeHistoryPath(requestId: number): string {
  return `/api/office/history?requestId=${requestId}`;
}

export function decidedQueueEntries<T extends { status: string }>(entries: T[]): T[] {
  return entries.filter((entry) => entry.status === "APPROVED" || entry.status === "REJECTED");
}

export async function loadOfficeHistory(
  requestId: number,
  fetchImpl: typeof fetch = fetch,
): Promise<OfficeHistoryResult> {
  if (!Number.isInteger(requestId) || requestId < 1) {
    return { ok: false, message: "Enter a valid request id." };
  }

  try {
    const response = await fetchImpl(officeHistoryPath(requestId), {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await readJson(response);
    if (!response.ok) {
      return { ok: false, message: errorMessage(body, response.status) };
    }
    const history = readHistory(readSuccessData(body));
    if (!history) {
      return { ok: false, message: "Could not read earlier decisions. Try again." };
    }
    return { ok: true, history };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

function readHistory(value: unknown): OfficeHistory | null {
  const data = readRecord(value);
  if (!data) return null;
  if (typeof data.studentName !== "string" || typeof data.universityId !== "string") return null;
  if (typeof data.officeName !== "string" || !Array.isArray(data.decisions)) return null;
  const decisions = data.decisions.map(readDecision);
  if (decisions.some((item) => item === null)) return null;
  return {
    studentName: data.studentName,
    universityId: data.universityId,
    officeName: data.officeName,
    decisions: decisions as OfficeHistoryDecision[],
  };
}

function readDecision(value: unknown): OfficeHistoryDecision | null {
  const data = readRecord(value);
  if (!data) return null;
  if (typeof data.requestId !== "number" || !Number.isInteger(data.requestId) || data.requestId < 1) {
    return null;
  }
  if (typeof data.academicYear !== "string" || typeof data.requestType !== "string") return null;
  if (data.status !== "APPROVED" && data.status !== "REJECTED") return null;
  return {
    requestId: data.requestId,
    academicYear: data.academicYear,
    requestType: data.requestType,
    status: data.status,
    comment: typeof data.comment === "string" ? data.comment : null,
    decidedAt: typeof data.decidedAt === "string" ? data.decidedAt : null,
    reviewerName: typeof data.reviewerName === "string" ? data.reviewerName : null,
  };
}

function readSuccessData(body: unknown): unknown {
  const envelope = readRecord(body);
  if (!envelope || envelope.success !== true) return null;
  return envelope.data;
}

function errorMessage(body: unknown, status: number): string {
  const envelope = readRecord(body);
  if (envelope && typeof envelope.error === "string" && envelope.error.trim()) {
    return envelope.error.trim();
  }
  if (status === 401) return "Sign in to continue.";
  if (status === 403) return "You cannot open this clearance request.";
  if (status === 404) return "That clearance request was not found.";
  return "Could not load earlier decisions. Try again.";
}

function readRecord(value: unknown): Record<string, unknown> | null {
  if (typeof value !== "object" || value === null || Array.isArray(value)) return null;
  return value as Record<string, unknown>;
}

async function readJson(response: Response): Promise<unknown> {
  try {
    return await response.json();
  } catch {
    return null;
  }
}
