import { z } from "zod";

export const ETHIOPIAN_PHONE_REGEX = /^(?:\+251 9\d{8}|07\d{8})$/;

export const registerSchema = z.object({
  universityId: z
    .string()
    .trim()
    .min(1, "Enter your University ID.")
    .max(32, "University ID must be 32 characters or fewer."),
  fullName: z
    .string()
    .trim()
    .min(2, "Enter your full name.")
    .max(160, "Full name must be 160 characters or fewer."),
  email: z
    .string()
    .trim()
    .min(1, "Enter your email address.")
    .email("Enter a valid email address.")
    .max(255, "Email must be 255 characters or fewer."),
  phone: z
    .string()
    .trim()
    .min(1, "Enter your phone number.")
    .regex(
      ETHIOPIAN_PHONE_REGEX,
      "Invalid phone number. Use +251 9XXXXXXXX (with a space after +251) or 07XXXXXXXX.",
    ),
  departmentId: z
    .string()
    .trim()
    .min(1, "Select your department.")
    .refine((value) => Number.isInteger(Number(value)) && Number(value) > 0, {
      message: "Select a valid department.",
    }),
  password: z
    .string()
    .min(8, "Password must be at least 8 characters.")
    .max(128, "Password must be 128 characters or fewer."),
});

export type RegisterFormValues = z.infer<typeof registerSchema>;

export type RegisterFieldName = keyof RegisterFormValues;

export type RegisterFieldErrors = Partial<Record<RegisterFieldName, string>>;

export type DepartmentOption = {
  id: number;
  name: string;
  code: string;
};

export const DEFAULT_DEPARTMENTS: DepartmentOption[] = [
  { id: 1, name: "Computer Science", code: "CS" },
  { id: 2, name: "Information Systems", code: "IS" },
  { id: 3, name: "Software Engineering", code: "SE" },
];

export type RegisterOutcome =
  | {
      ok: true;
      loggedIn: boolean;
      redirectTo: string;
    }
  | {
      ok: false;
      fieldErrors: RegisterFieldErrors;
      message: string;
    };

export function validateRegisterForm(
  values: RegisterFormValues,
): { success: true; data: RegisterFormValues } | { success: false; fieldErrors: RegisterFieldErrors } {
  const result = registerSchema.safeParse(values);
  if (result.success) {
    return { success: true, data: result.data };
  }

  const fieldErrors: RegisterFieldErrors = {};
  for (const issue of result.error.issues) {
    const field = issue.path[0];
    if (typeof field === "string" && !(field in fieldErrors)) {
      fieldErrors[field as RegisterFieldName] = issue.message;
    }
  }
  return { success: false, fieldErrors };
}

export async function loadDepartments(): Promise<DepartmentOption[]> {
  try {
    const response = await fetch("/api/departments", {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    if (!response.ok) return DEFAULT_DEPARTMENTS;
    const body: unknown = await response.json();
    if (typeof body !== "object" || body === null) return DEFAULT_DEPARTMENTS;
    const envelope = body as { success?: unknown; data?: unknown };
    if (envelope.success !== true || !Array.isArray(envelope.data)) {
      return DEFAULT_DEPARTMENTS;
    }
    const items = envelope.data.filter(isDepartmentOption);
    return items.length > 0 ? items : DEFAULT_DEPARTMENTS;
  } catch {
    return DEFAULT_DEPARTMENTS;
  }
}

export async function submitRegistration(values: RegisterFormValues): Promise<RegisterOutcome> {
  const cookiesBefore = typeof document !== "undefined" ? document.cookie : "";

  try {
    const response = await fetch("/api/auth/register", {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify({
        universityId: values.universityId.trim(),
        fullName: values.fullName.trim(),
        email: values.email.trim(),
        phone: values.phone.trim(),
        departmentId: Number(values.departmentId),
        password: values.password,
      }),
    });

    const body: unknown = await safeReadJson(response);
    if (response.ok && isSuccessEnvelope(body)) {
      const data = asRecord(body.data);
      const cookiesAfter = typeof document !== "undefined" ? document.cookie : "";
      const hasSessionFlag =
        data?.authenticated === true ||
        data?.loggedIn === true ||
        data?.session === true ||
        (cookiesAfter.length > 0 && cookiesAfter !== cookiesBefore);

      const redirectTo =
        typeof data?.redirectTo === "string" && data.redirectTo.startsWith("/")
          ? data.redirectTo
          : hasSessionFlag
            ? "/"
            : "/login?registered=1";

      return {
        ok: true,
        loggedIn: hasSessionFlag,
        redirectTo,
      };
    }

    return parseRegisterError(response.status, body);
  } catch {
    return {
      ok: false,
      fieldErrors: {},
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

function parseRegisterError(
  status: number,
  body: unknown,
): { ok: false; fieldErrors: RegisterFieldErrors; message: string } {
  const envelope = asRecord(body);
  const data = asRecord(envelope?.data) ?? envelope;
  const rawMessage =
    firstString(data?.message, data?.error, envelope?.message, envelope?.error) ?? "";
  const code = firstString(data?.code, envelope?.code)?.toUpperCase() ?? "";
  const field = firstString(data?.field, envelope?.field);

  const fieldErrors: RegisterFieldErrors = {};
  const serverFields = asRecord(data?.errors) ?? asRecord(envelope?.errors);
  if (serverFields) {
    for (const [key, value] of Object.entries(serverFields)) {
      if (typeof value === "string" && isRegisterField(key)) {
        fieldErrors[key] = value;
      }
    }
  }

  const lower = rawMessage.toLowerCase();

  if (
    status === 409 ||
    code.includes("DUPLICATE_UNIVERSITY_ID") ||
    field === "universityId" ||
    /university[\s_-]*id.*(already|exist|duplicate|taken|registered)|duplicate.*university[\s_-]*id/i.test(
      rawMessage,
    )
  ) {
    fieldErrors.universityId ??=
      "This University ID is already registered. If you already have an account, log in instead.";
  }

  if (
    code.includes("DUPLICATE_EMAIL") ||
    field === "email" ||
    /email.*(already|exist|duplicate|taken|registered)|duplicate.*email/i.test(rawMessage)
  ) {
    fieldErrors.email ??= "This email address is already in use.";
  }

  if (
    code.includes("INVALID_PHONE") ||
    field === "phone" ||
    lower.includes("phone")
  ) {
    fieldErrors.phone ??=
      "Invalid phone number. Enter +251 9XXXXXXXX or 07XXXXXXXX.";
  }

  if (field && isRegisterField(field) && !(field in fieldErrors) && rawMessage) {
    fieldErrors[field] = rawMessage;
  }

  const hasFieldErrors = Object.keys(fieldErrors).length > 0;
  const fallbackMessage =
    rawMessage ||
    (status === 409
      ? "An account with this University ID or email already exists."
      : hasFieldErrors
        ? "Registration failed. Review the highlighted fields and try again."
        : "Could not create the account. The server did not return a usable error. Try again.");

  return {
    ok: false,
    fieldErrors,
    message: fallbackMessage,
  };
}

function isDepartmentOption(value: unknown): value is DepartmentOption {
  if (typeof value !== "object" || value === null) return false;
  const dept = value as DepartmentOption;
  return (
    typeof dept.id === "number" &&
    Number.isFinite(dept.id) &&
    typeof dept.name === "string" &&
    typeof dept.code === "string"
  );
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

function isRegisterField(value: string): value is RegisterFieldName {
  return (
    value === "universityId" ||
    value === "fullName" ||
    value === "email" ||
    value === "phone" ||
    value === "departmentId" ||
    value === "password"
  );
}

async function safeReadJson(response: Response): Promise<unknown> {
  try {
    return await response.json();
  } catch {
    return null;
  }
}
