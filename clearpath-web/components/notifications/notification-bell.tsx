"use client";

import { useEffect, useId, useRef, useState } from "react";
import { formatBothCalendars } from "@/lib/ethiopianDate";
import {
  NOTIFICATION_POLL_MS,
  applyRead,
  loadInbox,
  markNotificationRead,
  unreadBadgeLabel,
  type Inbox,
  type InboxItem,
} from "@/lib/notifications";

const EMPTY_INBOX: Inbox = { unreadCount: 0, notifications: [] };

export function NotificationBell() {
  const panelId = useId();
  const rootRef = useRef<HTMLDivElement>(null);
  const [open, setOpen] = useState(false);
  const [inbox, setInbox] = useState<Inbox>(EMPTY_INBOX);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [openedId, setOpenedId] = useState<number | null>(null);
  const badge = unreadBadgeLabel(inbox.unreadCount);

  useEffect(() => {
    let active = true;

    async function refresh() {
      if (document.visibilityState === "hidden") return;
      const result = await loadInbox();
      if (!active) return;
      if (result.ok) {
        setInbox(result.inbox);
        setErrorMessage(null);
        return;
      }
      setErrorMessage(result.message);
    }

    void refresh();
    const timer = window.setInterval(() => {
      void refresh();
    }, NOTIFICATION_POLL_MS);

    function onVisible() {
      if (document.visibilityState === "visible") void refresh();
    }

    document.addEventListener("visibilitychange", onVisible);
    return () => {
      active = false;
      window.clearInterval(timer);
      document.removeEventListener("visibilitychange", onVisible);
    };
  }, []);

  useEffect(() => {
    if (!open) return;

    function onPointerDown(event: MouseEvent) {
      if (!rootRef.current?.contains(event.target as Node)) {
        setOpen(false);
      }
    }

    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") setOpen(false);
    }

    window.addEventListener("mousedown", onPointerDown);
    window.addEventListener("keydown", onKeyDown);
    return () => {
      window.removeEventListener("mousedown", onPointerDown);
      window.removeEventListener("keydown", onKeyDown);
    };
  }, [open]);

  async function openMessage(item: InboxItem) {
    setOpenedId(item.id);
    if (item.read) return;
    const result = await markNotificationRead(item.id);
    if (!result.ok) {
      setErrorMessage(result.message);
      return;
    }
    setInbox((current) => applyRead(current, result.item, result.unreadCount));
    setErrorMessage(null);
  }

  return (
    <div ref={rootRef} className="relative">
      <button
        type="button"
        aria-expanded={open}
        aria-controls={panelId}
        aria-label={badge ? `Notifications, ${inbox.unreadCount} unread` : "Notifications"}
        onClick={() => {
          setOpen((value) => {
            const next = !value;
            if (next) {
              void loadInbox().then((result) => {
                if (result.ok) {
                  setInbox(result.inbox);
                  setErrorMessage(null);
                }
              });
            }
            return next;
          });
        }}
        className="relative grid h-11 w-11 place-items-center rounded-full border border-line bg-surface text-ink transition hover:bg-background focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-primary"
      >
        <BellIcon />
        {badge ? (
          <span className="absolute -top-1 -right-1 grid min-h-5 min-w-5 place-items-center rounded-full bg-rejected px-1 text-[11px] font-semibold text-white">
            {badge}
          </span>
        ) : null}
      </button>

      {open ? (
        <div
          id={panelId}
          role="dialog"
          aria-label="Notifications"
          className="absolute top-[calc(100%+0.6rem)] right-0 z-30 w-[min(22.5rem,calc(100vw-1.5rem))] overflow-hidden rounded-2xl border border-line bg-surface shadow-lg"
        >
          <div className="border-b border-line px-4 py-3">
            <p className="text-sm font-semibold text-ink">Notifications</p>
            <p className="mt-0.5 text-xs text-muted">
              {inbox.unreadCount === 0
                ? "No unread messages."
                : `${inbox.unreadCount} unread. Open a message to mark it read.`}
            </p>
          </div>

          {errorMessage ? (
            <p className="px-4 py-3 text-sm text-rejected" role="alert">
              {errorMessage}
            </p>
          ) : null}

          {inbox.notifications.length === 0 ? (
            <p className="px-4 py-6 text-sm leading-relaxed text-muted">
              When an office decides on a clearance, the message appears here.
            </p>
          ) : (
            <ul className="max-h-80 overflow-y-auto">
              {inbox.notifications.map((item) => {
                const opened = openedId === item.id;
                const when = item.createdAt ? formatBothCalendars(item.createdAt) : null;
                return (
                  <li key={item.id} className="border-b border-line last:border-b-0">
                    <button
                      type="button"
                      onClick={() => {
                        void openMessage(item);
                      }}
                      className={`flex w-full flex-col gap-1 px-4 py-3 text-left transition hover:bg-background focus-visible:outline-2 focus-visible:outline-offset-[-2px] focus-visible:outline-primary ${
                        item.read ? "bg-surface" : "bg-primary/5"
                      }`}
                    >
                      <span className="flex items-start gap-2">
                        {item.read ? null : (
                          <span className="mt-1.5 h-2 w-2 shrink-0 rounded-full bg-primary" aria-hidden />
                        )}
                        <span className="text-sm leading-relaxed text-ink">{item.message}</span>
                      </span>
                      {when ? <span className="pl-4 text-xs text-muted">{when}</span> : null}
                      {opened ? (
                        <span className="pl-4 text-xs font-medium text-approved">Opened</span>
                      ) : null}
                    </button>
                  </li>
                );
              })}
            </ul>
          )}
        </div>
      ) : null}
    </div>
  );
}

function BellIcon() {
  return (
    <svg viewBox="0 0 24 24" className="h-5 w-5" fill="none" aria-hidden>
      <path
        d="M6.4 9.2a5.6 5.6 0 0 1 11.2 0c0 4.2 1.4 5.4 1.4 5.4H5s1.4-1.2 1.4-5.4Z"
        stroke="currentColor"
        strokeWidth="1.7"
        strokeLinejoin="round"
      />
      <path
        d="M10 18.2a2 2 0 0 0 4 0"
        stroke="currentColor"
        strokeWidth="1.7"
        strokeLinecap="round"
      />
    </svg>
  );
}
