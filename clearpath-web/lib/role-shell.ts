export type UserRole =
  | "STUDENT"
  | "OFFICE_STAFF"
  | "DEPARTMENT_HEAD"
  | "REGISTRAR"
  | "ADMIN";

export type ShellUser = {
  id: number;
  name: string;
  role: UserRole;
  department?: { id: number; name: string; code: string } | null;
  office?: { id: number; name: string; type: string } | null;
};

export type NavItem = {
  label: string;
  href: string;
};

const ROLE_NAV: Record<UserRole, NavItem[]> = {
  STUDENT: [
    { label: "Home", href: "/student" },
    { label: "New request", href: "/student/new" },
    { label: "Tracker", href: "/student/requests" },
  ],
  OFFICE_STAFF: [
    { label: "Queue", href: "/office" },
    { label: "History", href: "/office/history" },
  ],
  DEPARTMENT_HEAD: [
    { label: "Queue", href: "/office" },
    { label: "History", href: "/office/history" },
  ],
  REGISTRAR: [
    { label: "Ready for final", href: "/registrar" },
    { label: "Completed", href: "/registrar/completed" },
  ],
  ADMIN: [
    { label: "Reports", href: "/admin/reports" },
    { label: "Offices", href: "/admin/offices" },
    { label: "Users", href: "/admin/users" },
  ],
};

export function getNavItemsForRole(role: UserRole): NavItem[] {
  return ROLE_NAV[role];
}

export function hasDesktopSidebar(role: UserRole): boolean {
  return role !== "STUDENT";
}

export function formatRoleLabel(
  user: Pick<ShellUser, "role" | "office" | "department">,
): string {
  switch (user.role) {
    case "STUDENT":
      return "Student";
    case "REGISTRAR":
      return "Registrar";
    case "ADMIN":
      return "Admin";
    case "OFFICE_STAFF": {
      const officeName = user.office?.name?.trim();
      return officeName && officeName.length > 0 ? officeName : "Office";
    }
    case "DEPARTMENT_HEAD": {
      const deptName = user.department?.name?.trim();
      if (deptName && deptName.length > 0) return deptName;
      const officeName = user.office?.name?.trim();
      return officeName && officeName.length > 0 ? officeName : "Department";
    }
  }
}

export async function loadCurrentUser(): Promise<ShellUser | null> {
  try {
    const response = await fetch("/api/auth/me", {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    if (!response.ok) return null;
    const body: unknown = await response.json();
    if (typeof body !== "object" || body === null) return null;
    const envelope = body as { success?: unknown; data?: unknown };
    if (envelope.success !== true || !isShellUser(envelope.data)) return null;
    return envelope.data;
  } catch {
    return null;
  }
}

export async function logoutUser(): Promise<void> {
  try {
    await fetch("/api/auth/logout", {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
  } catch {
    // Redirect to login even if the network request fails.
  }
}

function isShellUser(value: unknown): value is ShellUser {
  if (typeof value !== "object" || value === null) return false;
  const user = value as ShellUser;
  return (
    typeof user.id === "number" &&
    typeof user.name === "string" &&
    isUserRole(user.role)
  );
}

function isUserRole(value: unknown): value is UserRole {
  return (
    value === "STUDENT" ||
    value === "OFFICE_STAFF" ||
    value === "DEPARTMENT_HEAD" ||
    value === "REGISTRAR" ||
    value === "ADMIN"
  );
}
