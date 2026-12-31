"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { NotificationBell } from "@/components/layout/notification-bell";
import { useLanguage } from "@/components/i18n/language-provider";

export function StudentBottomNav() {
  const pathname = usePathname();
  const { t } = useLanguage();
  const homeActive = pathname === "/student";
  const requestActive = pathname === "/student/new" || pathname.startsWith("/student/new/");

  return (
    <nav
      aria-label="Student shortcuts"
      className="fixed inset-x-0 bottom-0 z-40 border-t border-line bg-surface pb-[env(safe-area-inset-bottom)] sm:hidden"
    >
      <ul className="mx-auto grid max-w-6xl grid-cols-3">
        <li>
          <BottomLink href="/student" label={t("nav.home")} active={homeActive} />
        </li>
        <li>
          <BottomLink href="/student/new" label={t("nav.request")} active={requestActive} />
        </li>
        <li className="flex justify-center">
          <NotificationBell placement="nav" label={t("nav.alerts")} />
        </li>
      </ul>
    </nav>
  );
}

function BottomLink({
  href,
  label,
  active,
}: {
  href: string;
  label: string;
  active: boolean;
}) {
  return (
    <Link
      href={href}
      aria-current={active ? "page" : undefined}
      className={`flex min-h-14 flex-col items-center justify-center gap-0.5 px-2 text-xs font-medium transition focus-visible:outline-2 focus-visible:outline-offset-[-2px] focus-visible:outline-primary ${
        active ? "text-primary" : "text-muted"
      }`}
    >
      <span
        aria-hidden
        className={`h-1 w-8 rounded-full ${active ? "bg-primary" : "bg-transparent"}`}
      />
      {label}
    </Link>
  );
}
