"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useState } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { LanguageToggle } from "@/components/i18n/language-toggle";
import { ThemeToggle } from "@/components/theme/theme-toggle";
import { useLanguage } from "@/components/i18n/language-provider";
import { NotificationBell } from "@/components/layout/notification-bell";
import { StudentBottomNav } from "@/components/layout/student-bottom-nav";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { homeForRole } from "@/lib/auth";
import {
  formatRoleLabel,
  getNavItemsForRole,
  hasDesktopSidebar,
} from "@/lib/role-shell";

type RoleShellProps = {
  children: React.ReactNode;
};

export function RoleShell({ children }: RoleShellProps) {
  const pathname = usePathname();
  const router = useRouter();
  const { user, logout } = useAuth();
  const { locale, t } = useLanguage();
  const [loggingOut, setLoggingOut] = useState(false);

  if (!user) {
    return null;
  }

  const roleLabel = formatRoleLabel(user, locale);
  const personName = user.name;
  const navItems = getNavItemsForRole(user.role);
  const showSidebar = hasDesktopSidebar(user.role);
  const homeHref = homeForRole(user.role);

  async function handleLogout() {
    setLoggingOut(true);
    await logout();
    router.replace("/login");
    router.refresh();
  }

  return (
    <div className="min-h-screen bg-background">
      <header className="border-b border-line bg-surface">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-2 px-3 py-3 sm:gap-4 sm:px-8">
          <div className="flex min-w-0 items-center gap-2 sm:gap-3">
            <Link href={homeHref} className="flex shrink-0 items-center gap-2 rounded-xl focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-primary">
              <span className="grid h-9 w-9 place-items-center rounded-xl bg-primary text-white sm:h-10 sm:w-10">
                <svg viewBox="0 0 32 32" className="h-5 w-5" fill="none" aria-hidden>
                  <path
                    d="M8 24c0-7.5 2.2-9.5 8.5-9.5H24"
                    stroke="currentColor"
                    strokeWidth="1.8"
                    strokeLinecap="round"
                  />
                  <circle cx="24" cy="14.5" r="2" fill="currentColor" />
                  <circle cx="8" cy="24" r="1.6" fill="currentColor" />
                </svg>
              </span>
              <span className="text-base font-semibold tracking-tight text-ink sm:text-xl">
                ClearPath
              </span>
            </Link>
            <span className="truncate rounded-full border border-line bg-background px-2.5 py-0.5 text-xs font-medium text-muted">
              {roleLabel}
            </span>
          </div>

          <div className="flex min-w-0 shrink-0 items-center gap-2 sm:gap-3">
            {user.role === "STUDENT" ? (
              <div className="hidden sm:block">
                <NotificationBell />
              </div>
            ) : null}
            <ThemeToggle />
            <LanguageToggle />
            <span
              className="hidden max-w-[140px] truncate text-sm font-medium text-ink sm:inline sm:max-w-[200px]"
              title={personName}
            >
              {personName}
            </span>
            <Button
              variant="secondary"
              onClick={handleLogout}
              disabled={loggingOut}
              className="px-3 text-xs sm:px-5 sm:text-sm"
            >
              {loggingOut ? t("action.loggingOut") : t("action.logout")}
            </Button>
          </div>
        </div>

        <div className="mx-auto flex max-w-6xl items-center justify-between gap-2 border-t border-line px-3 py-1.5 text-xs text-muted sm:hidden">
          <span className="truncate font-medium text-ink">{personName}</span>
          <span className="shrink-0">{roleLabel}</span>
        </div>
      </header>

      <div
        className={`mx-auto max-w-6xl px-4 py-6 sm:px-8 ${
          showSidebar ? "lg:grid lg:grid-cols-[240px_minmax(0,1fr)] lg:gap-8" : ""
        } ${user.role === "STUDENT" ? "pb-28 sm:pb-8" : ""}`}
      >
        {showSidebar ? (
          <>
            <nav aria-label={`${roleLabel} navigation`} className="mb-6 lg:hidden">
              <Card className="p-3">
                <ul className="flex flex-wrap gap-2">
                  {navItems.map((item) => (
                    <NavLink
                      key={item.href}
                      href={item.href}
                      label={t(item.key)}
                      pathname={pathname}
                    />
                  ))}
                </ul>
              </Card>
            </nav>

            <aside aria-label={`${roleLabel} navigation`} className="hidden lg:block">
              <Card className="sticky top-6 p-3">
                <p className="px-3 py-2 text-xs font-medium tracking-[0.18em] text-muted uppercase">
                  {roleLabel}
                </p>
                <nav aria-label={`${roleLabel} navigation`}>
                  <ul className="mt-1 flex flex-col gap-1">
                    {navItems.map((item) => (
                      <NavLink
                        key={item.href}
                        href={item.href}
                        label={t(item.key)}
                        pathname={pathname}
                        stacked
                      />
                    ))}
                  </ul>
                </nav>
              </Card>
            </aside>
          </>
        ) : (
          <nav aria-label="Student navigation" className="mb-4 sm:mb-6">
            <Card className="p-3">
              <ul className="flex flex-wrap gap-2">
                {navItems.map((item) => (
                  <NavLink
                    key={item.href}
                    href={item.href}
                    label={t(item.key)}
                    pathname={pathname}
                    className={
                      item.href === "/student" || item.href === "/student/new"
                        ? "hidden sm:list-item"
                        : undefined
                    }
                  />
                ))}
              </ul>
            </Card>
          </nav>
        )}

        <div className="min-w-0">{children}</div>
      </div>
      {user.role === "STUDENT" ? <StudentBottomNav /> : null}
    </div>
  );
}

const ROOT_HREFS = new Set(["/student", "/office", "/department", "/registrar", "/admin"]);

function NavLink({
  href,
  label,
  pathname,
  stacked = false,
  className,
}: {
  href: string;
  label: string;
  pathname: string;
  stacked?: boolean;
  className?: string;
}) {
  const active = ROOT_HREFS.has(href)
    ? pathname === href
    : pathname === href || pathname.startsWith(`${href}/`);
  return (
    <li className={className}>
      <Link
        href={href}
        aria-current={active ? "page" : undefined}
        className={`${
          stacked ? "flex" : "inline-flex"
        } min-h-11 items-center rounded-xl px-3 text-sm font-medium transition focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-primary ${
          active ? "bg-primary text-white" : "text-ink hover:bg-background"
        }`}
      >
        {label}
      </Link>
    </li>
  );
}
