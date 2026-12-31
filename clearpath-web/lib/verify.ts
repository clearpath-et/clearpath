export type VerifyResult =
  | {
      valid: true;
      studentName: string;
      issuedAt: string | null;
    }
  | {
      valid: false;
    };

export type VerifyOutcome =
  | {
      ok: true;
      code: string;
      result: VerifyResult;
    }
  | {
      ok: false;
      message: string;
    };

export function normalizeVerifyCode(raw: string): string {
  const trimmed = raw.trim();
  if (!trimmed) return "";

  const verifyMatch = trimmed.match(/\/verify\/([^/?#]+)/i);
  const extracted = verifyMatch ? verifyMatch[1] : trimmed;
  try {
    return decodeURIComponent(extracted).trim().toUpperCase();
  } catch {
    return extracted.trim().toUpperCase();
  }
}

export async function verifyCertificate(rawCode: string): Promise<VerifyOutcome> {
  const code = normalizeVerifyCode(rawCode);
  if (!code) {
    return {
      ok: false,
      message: "Enter a certificate code like CP-2026-XXXXXX.",
    };
  }

  try {
    const response = await fetch(`/api/verify/${encodeURIComponent(code)}`, {
      method: "GET",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });

    if (response.status === 400 || response.status === 404) {
      return { ok: true, code, result: { valid: false } };
    }
    if (!response.ok) {
      return {
        ok: false,
        message: "Could not reach the verification service. Try again.",
      };
    }

    const body: unknown = await response.json();
    if (!isEnvelope(body)) {
      return { ok: true, code, result: { valid: false } };
    }

    const data = asRecord(body.data);
    if (data?.valid === true && typeof data.studentName === "string" && data.studentName.trim()) {
      return {
        ok: true,
        code,
        result: {
          valid: true,
          studentName: data.studentName.trim(),
          issuedAt: typeof data.issuedAt === "string" ? data.issuedAt : null,
        },
      };
    }

    return { ok: true, code, result: { valid: false } };
  } catch {
    return {
      ok: false,
      message: "Could not reach the verification service. Try again.",
    };
  }
}

function isEnvelope(value: unknown): value is { success: true; data: unknown } {
  if (typeof value !== "object" || value === null) return false;
  return (value as { success?: unknown }).success === true;
}

function asRecord(value: unknown): Record<string, unknown> | null {
  if (typeof value !== "object" || value === null || Array.isArray(value)) return null;
  return value as Record<string, unknown>;
}
