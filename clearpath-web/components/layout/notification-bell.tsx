"use client";

import { useRouter } from "next/navigation";
import { useCallback, useEffect, useRef, useState } from "react";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import {
  POLL_INTERVAL_MS,
  applyNotificationRead,
  formatNotificationTime,
  formatUnreadBadge,
  loadNotifications,
  markNotificationRead,
  type NotificationInbox,
  type NotificationItem,
} from "@/lib/notifications";

export function NotificationBell({
  placement = "header",
  label,
}: {
  placement?: "header" | "nav";
  label?: string;
}) {
  const router = useRouter();
  const containerRef = useRef<HTMLDivElement>(null);
  const [open, setOpen] = useState(false);
  const [inbox, setInbox] = useState<NotificationInbox | null>(null);
  const [pendingId, setPendingId] = useState<number | null>(null);

  const refresh = useCallback(async () => {
    const next = await loadNotifications();
    if (next) {
      setInbox(next);
    }
  }, []);

  useEffect(() => {
    let active = true;

    const poll = () => {
      if (typeof document !== "undefined" && document.visibilityState === "hidden") {
        return;
      }
      loadNotifications().then((next) => {
        if (active && next) {
          setInbox(next);
        }
      });
    };

    poll();
    const timer = window.setInterval(poll, POLL_INTERVAL_MS);

    const onVisibilityOrFocus = () => {
      if (document.visibilityState !== "hidden") {
        poll();
      }
    };
    window.addEventListener("focus", onVisibilityOrFocus);
    document.addEventListener("visibilitychange", onVisibilityOrFocus);

    return () => {
      active = false;
      window.clearInterval(timer);
      window.removeEventListener("focus", onVisibilityOrFocus);
      document.removeEventListener("visibilitychange", onVisibilityOrFocus);
    };
  }, []);

  useEffect(() => {
    if (!open) return;

    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setOpen(false);
      }
    };
    const onPointerDown = (event: MouseEvent | TouchEvent) => {
      const target = event.target as Node | null;
      if (containerRef.current && target && !containerRef.current.contains(target)) {
        setOpen(false);
      }
    };

    document.addEventListener("keydown", onKeyDown);
    document.addEventListener("mousedown", onPointerDown);
    document.addEventListener("touchstart", onPointerDown);
    return () => {
      document.removeEventListener("keydown", onKeyDown);
      document.removeEventListener("mousedown", onPointerDown);
      document.removeEventListener("touchstart", onPointerDown);
    };
  }, [open]);

  const unreadCount = inbox?.unreadCount ?? 0;
  const badge = formatUnreadBadge(unreadCount);
  const notifications = inbox?.notifications ?? [];

  function handleToggle() {
    const nextOpen = !open;
    setOpen(nextOpen);
    if (nextOpen) {
      void refresh();
    }
  }

  async function handleOpenNotification(item: NotificationItem) {
    if (!item.read) {
      setPendingId(item.id);
      const result = await markNotificationRead(item.id);
      setPendingId(null);
      if (result) {
        setInbox((prev) => (prev ? applyNotificationRead(prev, result) : prev));
      }
    }

    setOpen(false);
    if (item.requestId > 0) {
      router.push(`/student/requests/${item.requestId}`);
    }
  }

  const nav = placement === "nav";
  const visibleLabel = label ?? "Notifications";

  return (
    <div ref={containerRef} className={nav ? "relative flex w-full justify-center" : "relative"}>
      <button
        type="button"
        onClick={handleToggle}
        aria-expanded={open}
        aria-haspopup="dialog"
        aria-label={
          unreadCount > 0 ? `${visibleLabel} (${unreadCount} unread)` : visibleLabel
        }
        className={
          nav
            ? `relative flex min-h-14 w-full flex-col items-center justify-center gap-0.5 px-2 text-xs font-medium transition focus-visible:outline-2 focus-visible:outline-offset-[-2px] focus-visible:outline-primary ${
                open ? "text-primary" : "text-muted"
              }`
            : "relative inline-flex min-h-11 min-w-11 items-center justify-center rounded-full border border-line bg-surface text-ink transition hover:bg-background focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-primary"
        }
      >
        {nav ? (
          <span
            aria-hidden
            className={`h-1 w-8 rounded-full ${open ? "bg-primary" : "bg-transparent"}`}
          />
        ) : null}
        <span className="relative inline-flex">
          <svg viewBox="0 0 24 24" className="h-5 w-5" fill="none" aria-hidden>
            <path
              d="M15 17h5l-1.4-1.4A2 2 0 0 1 18 14.2V11a6 6 0 1 0-12 0v3.2a2 2 0 0 1-.6 1.4L4 17h5m6 0v1a3 3 0 1 1-6 0v-1m6 0H9"
              stroke="currentColor"
              strokeWidth="1.8"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </svg>
          {badge ? (
            <span
              aria-hidden
              className="absolute -top-1 -right-2 inline-flex min-w-5 items-center justify-center rounded-full bg-rejected px-1.5 py-0.5 text-[11px] leading-none font-semibold text-white"
            >
              {badge}
            </span>
          ) : null}
        </span>
        {nav ? visibleLabel : null}
      </button>

      {open ? (
        <div
          role="dialog"
          aria-label="Notifications"
          className={
            nav
              ? "absolute right-0 bottom-full z-50 mb-2 w-[min(calc(100vw-1.5rem),22rem)]"
              : "absolute right-0 z-50 mt-2 w-[min(calc(100vw-1.5rem),22rem)]"
          }
        >
          <Card className="p-3 shadow-lg">
            <div className="flex items-center justify-between gap-2 border-b border-line px-2 pb-2">
              <p className="text-sm font-semibold text-ink">Notifications</p>
              <span className="text-xs text-muted">
                {unreadCount > 0 ? `${unreadCount} unread` : "All caught up"}
              </span>
            </div>

            {inbox === null ? (
              <div className="space-y-2 p-2">
                <Skeleton className="h-4 w-3/4" />
                <Skeleton className="h-4 w-1/2" />
              </div>
            ) : notifications.length === 0 ? (
              <p className="px-2 py-4 text-sm text-muted">
                No updates yet. Office decisions and completions will appear here.
              </p>
            ) : (
              <ul className="mt-2 flex max-h-80 flex-col gap-1 overflow-y-auto">
                {notifications.map((item) => (
                  <li key={item.id}>
                    <button
                      type="button"
                      disabled={pendingId === item.id}
                      onClick={() => void handleOpenNotification(item)}
                      className={`flex w-full items-start gap-2.5 rounded-xl px-2.5 py-2.5 text-left transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${
                        item.read
                          ? "bg-surface text-muted hover:bg-background"
                          : "bg-background text-ink hover:bg-line/50"
                      }`}
                    >
                      <span
                        aria-hidden
                        className={`mt-1.5 h-2 w-2 shrink-0 rounded-full ${
                          item.read ? "bg-transparent" : "bg-primary"
                        }`}
                      />
                      <span className="min-w-0 flex-1">
                        <span
                          className={`block text-sm leading-snug ${
                            item.read ? "font-normal text-ink/80" : "font-medium text-ink"
                          }`}
                        >
                          {item.message}
                        </span>
                        <span className="mt-1 block text-xs text-muted">
                          {formatNotificationTime(item.createdAt)}
                        </span>
                      </span>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </Card>
        </div>
      ) : null}
    </div>
  );
}
