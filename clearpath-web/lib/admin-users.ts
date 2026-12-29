export type UserRole = "OFFICE_STAFF" | "DEPARTMENT_HEAD" | "REGISTRAR" | "ADMIN" | "STUDENT";

export type OfficeItem = {
  id: number;
  name: string;
  type: string;
};

export type AdminUser = {
  id: number;
  universityId: string;
  fullName: string;
  email: string;
  phone: string;
  role: UserRole;
  officeId: number | null;
  officeName: string | null;
  departmentId: number | null;
  departmentName: string | null;
  active: boolean;
};

export type CreateAdminUserInput = {
  universityId: string;
  fullName: string;
  email: string;
  phone: string;
  password: string;
  role: UserRole;
  officeId: number | null;
};

export async function loadOffices(): Promise<OfficeItem[]> {
  const response = await fetch("/api/offices", {
    method: "GET",
    credentials: "include",
    cache: "no-store",
    headers: { Accept: "application/json" },
  });
  const body: unknown = await response.json().catch(() => null);
  if (!response.ok || !isSuccessEnvelope<OfficeItem[]>(body) || !Array.isArray(body.data)) {
    throw new Error(extractError(body, "Could not load offices."));
  }
  return body.data;
}

export async function loadAdminUsers(): Promise<AdminUser[]> {
  const response = await fetch("/api/admin/users", {
    method: "GET",
    credentials: "include",
    cache: "no-store",
    headers: { Accept: "application/json" },
  });
  const body: unknown = await response.json().catch(() => null);
  if (!response.ok || !isSuccessEnvelope<AdminUser[]>(body) || !Array.isArray(body.data)) {
    throw new Error(extractError(body, "Could not load users."));
  }
  return body.data;
}

export async function createAdminUser(input: CreateAdminUserInput): Promise<AdminUser> {
  const response = await fetch("/api/admin/users", {
    method: "POST",
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify(input),
  });
  const body: unknown = await response.json().catch(() => null);
  if (!response.ok || !isSuccessEnvelope<AdminUser>(body)) {
    throw new Error(extractError(body, "Could not create user."));
  }
  return body.data;
}

export async function updateUserActive(userId: number, active: boolean): Promise<AdminUser> {
  const response = await fetch(`/api/admin/users/${userId}`, {
    method: "PATCH",
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify({ active }),
  });
  const body: unknown = await response.json().catch(() => null);
  if (!response.ok || !isSuccessEnvelope<AdminUser>(body)) {
    throw new Error(extractError(body, "Could not update user status."));
  }
  return body.data;
}

function isSuccessEnvelope<T>(body: unknown): body is { success: true; data: T } {
  if (typeof body !== "object" || body === null) return false;
  const envelope = body as { success?: unknown; data?: unknown };
  return envelope.success === true && envelope.data !== undefined;
}

function extractError(body: unknown, fallback: string): string {
  if (typeof body === "object" && body !== null) {
    const envelope = body as { success?: unknown; error?: unknown };
    if (envelope.success === false && typeof envelope.error === "string" && envelope.error) {
      return envelope.error;
    }
  }
  return fallback;
}
