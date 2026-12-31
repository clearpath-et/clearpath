export type VerifyView =
  | { kind: "valid"; code: string; studentName: string; issuedAt: string | null }
  | { kind: "invalid"; code: string }
  | { kind: "error"; code: string; message: string };

const CODE_PATTERN = /^CP-20\d{2}-[A-Z0-9]{6}$/;

export function normalizeVerifyCode(value: string): string {
  return value.trim().replace(/\s+/g, "").toUpperCase();
}

export function looksLikeVerifyCode(value: string): boolean {
  return CODE_PATTERN.test(normalizeVerifyCode(value));
}

export function verifyPath(code: string): string {
  return `/api/verify/${encodeURIComponent(normalizeVerifyCode(code))}`;
}

export function verifyPagePath(code: string): string {
  return `/verify/${encodeURIComponent(normalizeVerifyCode(code))}`;
}

export async function checkCertificate(
  codeText: string,
  fetchImpl: typeof fetch = fetch,
): Promise<VerifyView> {
  const code = normalizeVerifyCode(codeText);
  if (!code) {
    return { kind: "invalid", code };
  }

  try {
    const response = await fetchImpl(verifyPath(code), {
      method: "GET",
      credentials: "omit",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await readJson(response);
    if (!response.ok) {
      return {
        kind: "error",
        code,
        message: errorMessage(body, "Could not check that certificate. Try again."),
      };
    }
    const data = readSuccessData(body);
    if (!data || typeof data.valid !== "boolean") {
      return {
        kind: "error",
        code,
        message: "Could not read the certificate check. Try again.",
      };
    }
    if (!data.valid) {
      return { kind: "invalid", code };
    }
    const studentName = typeof data.studentName === "string" ? data.studentName.trim() : "";
    if (!studentName) {
      return { kind: "invalid", code };
    }
    return {
      kind: "valid",
      code,
      studentName,
      issuedAt: typeof data.issuedAt === "string" ? data.issuedAt : null,
    };
  } catch {
    return {
      kind: "error",
      code,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

function readSuccessData(body: unknown): Record<string, unknown> | null {
  if (typeof body !== "object" || body === null) return null;
  const envelope = body as { success?: unknown; data?: unknown };
  if (envelope.success !== true || typeof envelope.data !== "object" || envelope.data === null) {
    return null;
  }
  return envelope.data as Record<string, unknown>;
}

function errorMessage(body: unknown, fallback: string): string {
  if (typeof body === "object" && body !== null) {
    const error = (body as { error?: unknown }).error;
    if (typeof error === "string" && error.trim()) return error.trim();
  }
  return fallback;
}

async function readJson(response: Response): Promise<unknown> {
  try {
    return await response.json();
  } catch {
    return null;
  }
}
