export type HealthReport = "ok" | "not-ok";

export async function checkHealth(): Promise<HealthReport> {
  try {
    const response = await fetch("/api/health", {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    if (!response.ok) return "not-ok";
    const body: unknown = await response.json();
    return isHealthy(body) ? "ok" : "not-ok";
  } catch {
    return "not-ok";
  }
}

function isHealthy(body: unknown): boolean {
  if (typeof body !== "object" || body === null) return false;
  const envelope = body as { success?: unknown; data?: unknown };
  if (envelope.success !== true) return false;
  if (typeof envelope.data !== "object" || envelope.data === null) return false;
  return (envelope.data as { status?: unknown }).status === "ok";
}
