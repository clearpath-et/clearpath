import { canCancelRequest } from "./cancel-rules";
import { readClearanceRequest, type ClearanceRequestView } from "./request";

export { canCancelRequest };

export type CancelResult =
  | { ok: true; request: ClearanceRequestView }
  | { ok: false; status?: number; message: string };

export async function cancelClearanceRequest(
  requestId: number,
  fetchImpl: typeof fetch = fetch,
): Promise<CancelResult> {
  try {
    const response = await fetchImpl(`/api/requests/${requestId}/cancel`, {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await safeReadJson(response);
    if (response.ok && isSuccessEnvelope(body)) {
      const request = readClearanceRequest(body.data);
      if (!request) {
        return {
          ok: false,
          message: "The request was cancelled, but the reply could not be read. Refresh to check.",
        };
      }
      return { ok: true, request };
    }
    return {
      ok: false,
      status: response.status,
      message: cancelErrorMessage(response.status, body),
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
  if (status === 401) return "Sign in again to cancel this request.";
  if (status === 403) return "Only the student who submitted this request can cancel it.";
  if (status === 404) return "That clearance request was not found.";
  if (status === 409) return "You can cancel only while every office step is still pending.";
  return "Could not cancel this request. Try again.";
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
