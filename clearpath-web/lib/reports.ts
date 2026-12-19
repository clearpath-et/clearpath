export type OfficePending = {
  id: number;
  name: string;
  pending: number;
};

export type ReportSummary = {
  total: number;
  pending: number;
  rejected: number;
  completed: number;
  offices: OfficePending[];
};

export async function loadReportSummary(): Promise<ReportSummary> {
  const response = await fetch("/api/admin/reports/summary", {
    method: "GET",
    credentials: "include",
    cache: "no-store",
    headers: { Accept: "application/json" },
  });
  const body: unknown = await response.json();
  if (!response.ok || !isSummaryEnvelope(body)) {
    throw new Error("Could not load the report");
  }
  return body.data;
}

function isSummaryEnvelope(body: unknown): body is { success: true; data: ReportSummary } {
  if (typeof body !== "object" || body === null) return false;
  const envelope = body as { success?: unknown; data?: unknown };
  if (envelope.success !== true || typeof envelope.data !== "object" || envelope.data === null) {
    return false;
  }
  const data = envelope.data as ReportSummary;
  return (
    isCount(data.total) &&
    isCount(data.pending) &&
    isCount(data.rejected) &&
    isCount(data.completed) &&
    Array.isArray(data.offices) &&
    data.offices.every(isOfficePending)
  );
}

function isOfficePending(value: unknown): value is OfficePending {
  if (typeof value !== "object" || value === null) return false;
  const office = value as OfficePending;
  return typeof office.id === "number" && typeof office.name === "string" && isCount(office.pending);
}

function isCount(value: unknown): value is number {
  return typeof value === "number" && Number.isFinite(value) && value >= 0;
}
