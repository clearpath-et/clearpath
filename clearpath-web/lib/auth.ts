export type UserRole =
  | "STUDENT"
  | "OFFICE_STAFF"
  | "DEPARTMENT_HEAD"
  | "REGISTRAR"
  | "ADMIN";

export type AuthUser = {
  id: number;
  name: string;
  role: UserRole;
  department?: { id: number; name: string; code: string } | null;
  office?: { id: number; name: string; type: string } | null;
};

export type AuthStatus = "loading" | "authenticated" | "unauthenticated" | "error";

export type SessionResult =
  | { status: "authenticated"; user: AuthUser }
  | { status: "unauthenticated"; message: string | null }
  | { status: "error"; message: string };

export type GuardDecision =
  | { type: "wait" }
  | { type: "allow" }
  | { type: "error" }
  | { type: "redirect"; href: string };

const ROLE_HOME: Record<UserRole, string> = {
  STUDENT: "/student",
  OFFICE_STAFF: "/office",
  DEPARTMENT_HEAD: "/department",
  REGISTRAR: "/registrar",
  ADMIN: "/admin",
};

const PATH_ROLES: { prefix: string; roles: UserRole[] }[] = [
  { prefix: "/student", roles: ["STUDENT"] },
  { prefix: "/office", roles: ["OFFICE_STAFF", "DEPARTMENT_HEAD"] },
  { prefix: "/department", roles: ["DEPARTMENT_HEAD"] },
  { prefix: "/registrar", roles: ["REGISTRAR"] },
  { prefix: "/admin", roles: ["ADMIN"] },
  {
    prefix: "/account",
    roles: ["STUDENT", "OFFICE_STAFF", "DEPARTMENT_HEAD", "REGISTRAR", "ADMIN"],
  },
];

export function isUserRole(value: unknown): value is UserRole {
  return (
    value === "STUDENT" ||
    value === "OFFICE_STAFF" ||
    value === "DEPARTMENT_HEAD" ||
    value === "REGISTRAR" ||
    value === "ADMIN"
  );
}

export function isAuthUser(value: unknown): value is AuthUser {
  if (typeof value !== "object" || value === null) return false;
  const user = value as AuthUser;
  return typeof user.id === "number" && typeof user.name === "string" && isUserRole(user.role);
}

export function homeForRole(role: unknown): string {
  if (isUserRole(role)) return ROLE_HOME[role];
  return "/login";
}

export function allowedRolesForPath(pathname: string): UserRole[] | null {
  const path = normalizePath(pathname);
  for (const entry of PATH_ROLES) {
    if (path === entry.prefix || path.startsWith(`${entry.prefix}/`)) {
      return entry.roles;
    }
  }
  return null;
}

export function pathAllowedForRole(role: UserRole, pathname: string): boolean {
  const allowed = allowedRolesForPath(pathname);
  if (!allowed) return true;
  return allowed.includes(role);
}

export function isProtectedPath(pathname: string): boolean {
  return allowedRolesForPath(pathname) !== null;
}

export function guardDecision(
  status: AuthStatus,
  user: AuthUser | null,
  pathname: string,
): GuardDecision {
  if (status === "loading") return { type: "wait" };
  if (status === "error") return { type: "error" };
  if (status !== "authenticated" || !user) {
    return { type: "redirect", href: "/login" };
  }
  if (!pathAllowedForRole(user.role, pathname)) {
    return { type: "redirect", href: homeForRole(user.role) };
  }
  return { type: "allow" };
}

export async function loadSession(): Promise<SessionResult> {
  try {
    const response = await fetch("/api/auth/me", {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });

    if (response.status === 401) {
      return { status: "unauthenticated", message: null };
    }
    if (response.status === 403) {
      return { status: "unauthenticated", message: "This account is disabled." };
    }
    if (!response.ok) {
      return {
        status: "error",
        message: "Could not check your session. Try again.",
      };
    }

    const body: unknown = await response.json();
    const user = readUser(body);
    if (!user) {
      return {
        status: "error",
        message: "Could not read the current user. Try again.",
      };
    }
    return { status: "authenticated", user };
  } catch {
    return {
      status: "error",
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

export async function logoutSession(): Promise<void> {
  try {
    await fetch("/api/auth/logout", {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
  } catch {
    // The login page still opens even if logout could not reach the API.
  }
}

function readUser(body: unknown): AuthUser | null {
  if (typeof body !== "object" || body === null) return null;
  const envelope = body as { success?: unknown; data?: unknown };
  if (envelope.success !== true || !isAuthUser(envelope.data)) return null;
  return envelope.data;
}

function normalizePath(pathname: string): string {
  if (pathname.length > 1 && pathname.endsWith("/")) {
    return pathname.slice(0, -1);
  }
  return pathname;
}
