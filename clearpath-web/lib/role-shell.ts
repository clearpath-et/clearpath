import type { AuthUser, UserRole } from "@/lib/auth";

export type { AuthUser as ShellUser, UserRole };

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
    { label: "Home", href: "/office" },
    { label: "History", href: "/office/history" },
  ],
  DEPARTMENT_HEAD: [
    { label: "Home", href: "/department" },
    { label: "Queue", href: "/office" },
    { label: "History", href: "/office/history" },
  ],
  REGISTRAR: [
    { label: "Home", href: "/registrar" },
    { label: "Completed", href: "/registrar/completed" },
  ],
  ADMIN: [
    { label: "Home", href: "/admin" },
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
  user: Pick<AuthUser, "role" | "office" | "department">,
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
