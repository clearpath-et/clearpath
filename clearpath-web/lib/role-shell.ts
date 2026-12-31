import type { AuthUser, UserRole } from "@/lib/auth";
import { officeLabel, t, type Locale, type MessageKey } from "@/lib/i18n";

export type { AuthUser as ShellUser, UserRole };

export type NavItem = {
  key: MessageKey;
  href: string;
};

const ACCOUNT_NAV: NavItem = { key: "nav.account", href: "/account" };

const ROLE_NAV: Record<UserRole, NavItem[]> = {
  STUDENT: [
    { key: "nav.home", href: "/student" },
    { key: "nav.newRequest", href: "/student/new" },
    { key: "nav.history", href: "/student/requests" },
    ACCOUNT_NAV,
  ],
  OFFICE_STAFF: [
    { key: "nav.home", href: "/office" },
    { key: "nav.history", href: "/office/history" },
    ACCOUNT_NAV,
  ],
  DEPARTMENT_HEAD: [
    { key: "nav.home", href: "/department" },
    { key: "nav.queue", href: "/office" },
    { key: "nav.history", href: "/office/history" },
    ACCOUNT_NAV,
  ],
  REGISTRAR: [
    { key: "nav.home", href: "/registrar" },
    { key: "nav.completed", href: "/registrar/completed" },
    ACCOUNT_NAV,
  ],
  ADMIN: [
    { key: "nav.home", href: "/admin" },
    { key: "nav.reports", href: "/admin/reports" },
    { key: "nav.offices", href: "/admin/offices" },
    { key: "nav.users", href: "/admin/users" },
    ACCOUNT_NAV,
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
  locale: Locale = "en",
): string {
  switch (user.role) {
    case "STUDENT":
      return t(locale, "role.student");
    case "REGISTRAR":
      return t(locale, "role.registrar");
    case "ADMIN":
      return t(locale, "role.admin");
    case "OFFICE_STAFF": {
      const officeName = user.office?.name?.trim();
      if (officeName && officeName.length > 0) {
        return officeLabel(locale, user.office?.type, officeName);
      }
      return t(locale, "role.office");
    }
    case "DEPARTMENT_HEAD": {
      const deptName = user.department?.name?.trim();
      if (deptName && deptName.length > 0) return deptName;
      const officeName = user.office?.name?.trim();
      if (officeName && officeName.length > 0) {
        return officeLabel(locale, user.office?.type, officeName);
      }
      return t(locale, "role.department");
    }
  }
}
