import type { UserRole } from "@/lib/auth";

const ETHIOPIAN_PHONE_REGEX = /^(?:\+251 9\d{8}|07\d{8})$/;

export type AdminOffice = {
  id: number;
  name: string;
  type: string;
};

export type AdminDepartment = {
  id: number;
  name: string;
  code: string;
};

export type AdminUser = {
  id: number;
  universityId: string;
  fullName: string;
  email: string;
  phone: string;
  role: UserRole;
  departmentId: number | null;
  officeId: number | null;
  active: boolean;
};

export type AdminUserFormValues = {
  universityId: string;
  fullName: string;
  email: string;
  phone: string;
  password: string;
  role: UserRole | "";
  departmentId: string;
  officeId: string;
};

export type AdminUserFieldName = keyof AdminUserFormValues;
export type AdminUserFieldErrors = Partial<Record<AdminUserFieldName, string>>;

export type AdminUsersOutcome =
  | { ok: true; users: AdminUser[] }
  | { ok: false; message: string };

export type AdminUserSaveOutcome =
  | { ok: true; user: AdminUser }
  | { ok: false; message: string; fieldErrors: AdminUserFieldErrors };

export const EMPTY_USER_FORM: AdminUserFormValues = {
  universityId: "",
  fullName: "",
  email: "",
  phone: "",
  password: "",
  role: "OFFICE_STAFF",
  departmentId: "",
  officeId: "",
};

const STAFF_OFFICE_TYPES = new Set(["LIBRARY", "DORMITORY", "CAFETERIA"]);

export function roleLabel(role: string): string {
  switch (role) {
    case "STUDENT":
      return "Student";
    case "OFFICE_STAFF":
      return "Office staff";
    case "DEPARTMENT_HEAD":
      return "Department head";
    case "REGISTRAR":
      return "Registrar";
    case "ADMIN":
      return "Admin";
    default:
      return role;
  }
}

export function needsDepartment(role: string): boolean {
  return role === "STUDENT" || role === "DEPARTMENT_HEAD";
}

export function needsOffice(role: string): boolean {
  return role === "OFFICE_STAFF" || role === "DEPARTMENT_HEAD" || role === "REGISTRAR";
}

export function officesForRole(role: string, offices: AdminOffice[]): AdminOffice[] {
  if (role === "OFFICE_STAFF") {
    return offices.filter((office) => STAFF_OFFICE_TYPES.has(office.type));
  }
  if (role === "DEPARTMENT_HEAD") {
    return offices.filter((office) => office.type === "DEPARTMENT");
  }
  if (role === "REGISTRAR") {
    return offices.filter((office) => office.type === "REGISTRAR");
  }
  return [];
}

export function officeName(officeId: number | null, offices: AdminOffice[]): string {
  if (officeId == null) return "None";
  return offices.find((office) => office.id === officeId)?.name ?? "Office";
}

export function departmentName(
  departmentId: number | null,
  departments: AdminDepartment[],
): string {
  if (departmentId == null) return "None";
  return departments.find((department) => department.id === departmentId)?.name ?? "Department";
}

export function validateAdminUserForm(
  values: AdminUserFormValues,
): { success: true } | { success: false; fieldErrors: AdminUserFieldErrors } {
  const fieldErrors: AdminUserFieldErrors = {};
  const universityId = values.universityId.trim();
  const fullName = values.fullName.trim();
  const email = values.email.trim();
  const phone = values.phone.trim();
  const password = values.password;

  if (!universityId) fieldErrors.universityId = "Enter a university ID.";
  else if (universityId.length > 32) fieldErrors.universityId = "University ID is too long.";

  if (fullName.length < 2) fieldErrors.fullName = "Enter a full name.";
  else if (fullName.length > 160) fieldErrors.fullName = "Full name is too long.";

  if (!email) fieldErrors.email = "Enter an email.";
  else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || email.length > 255) {
    fieldErrors.email = "Enter a valid email.";
  }

  if (!phone) fieldErrors.phone = "Enter a phone number.";
  else if (!ETHIOPIAN_PHONE_REGEX.test(phone)) {
    fieldErrors.phone = "Enter a phone number like +251 9XXXXXXXX or 07XXXXXXXX.";
  }

  if (!values.role) fieldErrors.role = "Choose a role.";

  if (password.length < 8) fieldErrors.password = "Password must be at least 8 characters.";
  else if (password.length > 128) fieldErrors.password = "Password is too long.";

  if (needsDepartment(values.role) && !positiveId(values.departmentId)) {
    fieldErrors.departmentId = "Select a department.";
  }
  if (needsOffice(values.role) && !positiveId(values.officeId)) {
    fieldErrors.officeId = "Select an office from the list.";
  }

  return Object.keys(fieldErrors).length > 0
    ? { success: false, fieldErrors }
    : { success: true };
}

export function createUserPayload(values: AdminUserFormValues): Record<string, unknown> {
  const role = values.role;
  return {
    universityId: values.universityId.trim(),
    fullName: values.fullName.trim(),
    email: values.email.trim(),
    phone: values.phone.trim(),
    password: values.password,
    role,
    departmentId: needsDepartment(role) ? Number(values.departmentId) : null,
    officeId: needsOffice(role) ? Number(values.officeId) : null,
  };
}

export async function loadAdminUsers(): Promise<AdminUsersOutcome> {
  const result = await loadItems("/api/admin/users", readUser, "Could not load users. Try again.");
  return result.ok ? { ok: true, users: result.items } : result;
}

export async function loadAdminOffices(): Promise<
  { ok: true; offices: AdminOffice[] } | { ok: false; message: string }
> {
  const result = await loadItems(
    "/api/admin/offices",
    readOffice,
    "Could not load offices. Try again.",
  );
  return result.ok ? { ok: true, offices: result.items } : result;
}

export async function loadAdminDepartments(): Promise<
  { ok: true; departments: AdminDepartment[] } | { ok: false; message: string }
> {
  const result = await loadItems(
    "/api/departments",
    readDepartment,
    "Could not load departments. Try again.",
  );
  return result.ok ? { ok: true, departments: result.items } : result;
}

export async function createAdminUser(values: AdminUserFormValues): Promise<AdminUserSaveOutcome> {
  return saveUser("/api/admin/users", "POST", createUserPayload(values));
}

export async function disableAdminUser(id: number): Promise<AdminUserSaveOutcome> {
  return saveUser(`/api/admin/users/${id}/disable`, "POST", {});
}

export async function enableAdminUser(id: number): Promise<AdminUserSaveOutcome> {
  return saveUser(`/api/admin/users/${id}/enable`, "POST", {});
}

async function loadItems<T>(
  path: string,
  readItem: (value: unknown) => T | null,
  fallback: string,
): Promise<{ ok: true; items: T[] } | { ok: false; message: string }> {
  try {
    const response = await fetch(path, {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await readJson(response);
    if (!response.ok) {
      return { ok: false, message: errorMessage(body, fallback) };
    }
    const data = readSuccessData(body);
    if (!Array.isArray(data)) {
      return { ok: false, message: fallback };
    }
    const items = data.map(readItem);
    if (items.some((item) => item === null)) {
      return { ok: false, message: fallback };
    }
    return { ok: true, items: items as T[] };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

async function saveUser(
  path: string,
  method: "POST" | "PUT",
  payload: Record<string, unknown>,
): Promise<AdminUserSaveOutcome> {
  try {
    const response = await fetch(path, {
      method,
      credentials: "include",
      cache: "no-store",
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
      },
      body: method === "POST" && Object.keys(payload).length === 0 ? undefined : JSON.stringify(payload),
    });
    const body: unknown = await readJson(response);
    if (!response.ok) {
      const message = errorMessage(body, "Could not save the user. Try again.");
      return { ok: false, message, fieldErrors: fieldErrorsFromMessage(message) };
    }
    const user = readUser(readSuccessData(body));
    if (!user) {
      return { ok: false, message: "Could not read the saved user. Try again.", fieldErrors: {} };
    }
    return { ok: true, user };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
      fieldErrors: {},
    };
  }
}

function fieldErrorsFromMessage(message: string): AdminUserFieldErrors {
  const lower = message.toLowerCase();
  if (lower.includes("university id")) return { universityId: message };
  if (lower.includes("email")) return { email: message };
  if (lower.includes("phone")) return { phone: message };
  if (lower.includes("password")) return { password: message };
  if (lower.includes("department")) return { departmentId: message };
  if (lower.includes("office")) return { officeId: message };
  if (lower.includes("role")) return { role: message };
  return {};
}

function readUser(value: unknown): AdminUser | null {
  const user = readRecord(value);
  if (!user) return null;
  if (!isId(user.id) || typeof user.universityId !== "string" || typeof user.fullName !== "string") {
    return null;
  }
  if (typeof user.email !== "string" || typeof user.phone !== "string" || !isRole(user.role)) {
    return null;
  }
  if (typeof user.active !== "boolean") return null;
  return {
    id: user.id,
    universityId: user.universityId,
    fullName: user.fullName,
    email: user.email,
    phone: user.phone,
    role: user.role,
    departmentId: readNullableId(user.departmentId),
    officeId: readNullableId(user.officeId),
    active: user.active,
  };
}

function readOffice(value: unknown): AdminOffice | null {
  const office = readRecord(value);
  if (!office || !isId(office.id) || typeof office.name !== "string" || typeof office.type !== "string") {
    return null;
  }
  return { id: office.id, name: office.name, type: office.type };
}

function readDepartment(value: unknown): AdminDepartment | null {
  const department = readRecord(value);
  if (
    !department ||
    !isId(department.id) ||
    typeof department.name !== "string" ||
    typeof department.code !== "string"
  ) {
    return null;
  }
  return { id: department.id, name: department.name, code: department.code };
}

function readSuccessData(body: unknown): unknown {
  const envelope = readRecord(body);
  if (!envelope || envelope.success !== true) return null;
  return envelope.data;
}

function errorMessage(body: unknown, fallback: string): string {
  const envelope = readRecord(body);
  if (envelope && typeof envelope.error === "string" && envelope.error.trim()) {
    return envelope.error.trim();
  }
  return fallback;
}

function readRecord(value: unknown): Record<string, unknown> | null {
  if (typeof value !== "object" || value === null || Array.isArray(value)) return null;
  return value as Record<string, unknown>;
}

function isId(value: unknown): value is number {
  return typeof value === "number" && Number.isInteger(value) && value > 0;
}

function readNullableId(value: unknown): number | null {
  if (value == null) return null;
  return isId(value) ? value : null;
}

function isRole(value: unknown): value is UserRole {
  return (
    value === "STUDENT" ||
    value === "OFFICE_STAFF" ||
    value === "DEPARTMENT_HEAD" ||
    value === "REGISTRAR" ||
    value === "ADMIN"
  );
}

function positiveId(value: string): boolean {
  const id = Number(value);
  return Number.isInteger(id) && id > 0;
}

async function readJson(response: Response): Promise<unknown> {
  try {
    return await response.json();
  } catch {
    return null;
  }
}
