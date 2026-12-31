export type ChangePasswordValues = {
  currentPassword: string;
  newPassword: string;
  confirmPassword: string;
};

export type ChangePasswordFieldName = keyof ChangePasswordValues;
export type ChangePasswordFieldErrors = Partial<Record<ChangePasswordFieldName, string>>;

export type ChangePasswordOutcome =
  | { ok: true; message: string }
  | { ok: false; fieldErrors: ChangePasswordFieldErrors; message: string };

const MIN_PASSWORD = 8;

export function passwordsMatch(values: Pick<ChangePasswordValues, "newPassword" | "confirmPassword">): boolean {
  return values.newPassword.length > 0 && values.newPassword === values.confirmPassword;
}

export function canSubmitChangePassword(values: ChangePasswordValues): boolean {
  return values.currentPassword.length > 0 && passwordsMatch(values);
}

export function validateChangePasswordForm(
  values: ChangePasswordValues,
): { success: true; data: { currentPassword: string; newPassword: string } } | {
  success: false;
  fieldErrors: ChangePasswordFieldErrors;
} {
  const fieldErrors: ChangePasswordFieldErrors = {};
  if (!values.currentPassword) {
    fieldErrors.currentPassword = "Enter your current password.";
  }
  if (!values.newPassword) {
    fieldErrors.newPassword = "Enter a new password.";
  } else if (values.newPassword.length < MIN_PASSWORD) {
    fieldErrors.newPassword = "Password must be at least 8 characters.";
  } else if (values.currentPassword && values.newPassword === values.currentPassword) {
    fieldErrors.newPassword = "Choose a new password that is different from the current one.";
  }
  if (!values.confirmPassword) {
    fieldErrors.confirmPassword = "Confirm the new password.";
  } else if (values.newPassword !== values.confirmPassword) {
    fieldErrors.confirmPassword = "The new passwords do not match.";
  }
  if (Object.keys(fieldErrors).length > 0) {
    return { success: false, fieldErrors };
  }
  return {
    success: true,
    data: {
      currentPassword: values.currentPassword,
      newPassword: values.newPassword,
    },
  };
}

export async function submitChangePassword(values: {
  currentPassword: string;
  newPassword: string;
}): Promise<ChangePasswordOutcome> {
  try {
    const response = await fetch("/api/auth/change-password", {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify(values),
    });
    const body: unknown = await safeReadJson(response);
    if (response.ok && isSuccessEnvelope(body)) {
      const data = asRecord(body.data);
      const message =
        (data && typeof data.message === "string" && data.message.trim()) ||
        "Your password was updated. Sign in with the new password next time.";
      return { ok: true, message };
    }
    const message = changeErrorMessage(response.status, body);
    const fieldErrors: ChangePasswordFieldErrors = {};
    if (message === "Current password is incorrect.") {
      fieldErrors.currentPassword = message;
    } else if (
      message.startsWith("Password must") ||
      message.startsWith("Choose a new password")
    ) {
      fieldErrors.newPassword = message;
    }
    return { ok: false, fieldErrors, message };
  } catch {
    return {
      ok: false,
      fieldErrors: {},
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

function changeErrorMessage(status: number, body: unknown): string {
  const envelope = asRecord(body);
  const raw = firstString(envelope?.error, envelope?.message);
  if (raw) return raw;
  if (status === 401) return "Sign in to continue.";
  return "Could not update the password. Try again.";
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
