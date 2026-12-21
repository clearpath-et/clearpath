import { z } from "zod";

export const loginSchema = z.object({
  identifier: z
    .string()
    .trim()
    .min(1, "Enter your university ID or email.")
    .max(255, "University ID or email must be 255 characters or fewer."),
  password: z.string().min(1, "Enter your password."),
});

export type LoginFormValues = z.infer<typeof loginSchema>;

export type LoginFieldName = keyof LoginFormValues;

export type LoginFieldErrors = Partial<Record<LoginFieldName, string>>;

export type LoginOutcome =
  | {
      ok: true;
      redirectTo: string;
    }
  | {
      ok: false;
      fieldErrors: LoginFieldErrors;
      message: string;
    };

const ROLE_HOME: Record<string, string> = {
  STUDENT: "/",
  OFFICE_STAFF: "/",
  DEPARTMENT_HEAD: "/",
  REGISTRAR: "/",
  ADMIN: "/admin/reports",
};

export function homeForRole(role: unknown): string {
  if (typeof role === "string" && role in ROLE_HOME) {
    return ROLE_HOME[role];
  }
  return "/";
}

export function validateLoginForm(
  values: LoginFormValues,
): { success: true; data: LoginFormValues } | { success: false; fieldErrors: LoginFieldErrors } {
  const result = loginSchema.safeParse(values);
  if (result.success) {
    return { success: true, data: result.data };
  }

  const fieldErrors: LoginFieldErrors = {};
  for (const issue of result.error.issues) {
    const field = issue.path[0];
    if (typeof field === "string" && !(field in fieldErrors)) {
      fieldErrors[field as LoginFieldName] = issue.message;
    }
  }
  return { success: false, fieldErrors };
}

export async function submitLogin(values: LoginFormValues): Promise<LoginOutcome> {
  try {
    const response = await fetch("/api/auth/login", {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify({
        login: values.identifier.trim(),
        password: values.password,
      }),
    });

    const body: unknown = await safeReadJson(response);
    if (response.ok && isSuccessEnvelope(body)) {
      const data = asRecord(body.data);
      return {
        ok: true,
        redirectTo: homeForRole(data?.role),
      };
    }

    return {
      ok: false,
      fieldErrors: {},
      message: loginErrorMessage(response.status, body),
    };
  } catch {
    return {
      ok: false,
      fieldErrors: {},
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

function loginErrorMessage(status: number, body: unknown): string {
  const envelope = asRecord(body);
  const raw = firstString(envelope?.error, envelope?.message);
  if (raw) return raw;
  if (status === 401) return "University ID or password is incorrect.";
  if (status === 403) return "This account is disabled.";
  return "Could not sign you in. Try again.";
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
