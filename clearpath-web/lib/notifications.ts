export type NotificationItem = {
  id: number;
  requestId: number;
  message: string;
  read: boolean;
  createdAt: string;
};

export type NotificationInbox = {
  unreadCount: number;
  notifications: NotificationItem[];
};

export type NotificationReadResult = {
  notification: NotificationItem;
  unreadCount: number;
};

export const POLL_INTERVAL_MS = 20_000;

export async function loadNotifications(): Promise<NotificationInbox | null> {
  try {
    const response = await fetch("/api/notifications", {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    if (!response.ok) return null;
    const body: unknown = await response.json();
    if (!isEnvelope(body) || !isNotificationInbox(body.data)) return null;
    return body.data;
  } catch {
    return null;
  }
}

export async function markNotificationRead(
  id: number,
): Promise<NotificationReadResult | null> {
  try {
    const response = await fetch(`/api/notifications/${id}/read`, {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    if (!response.ok) return null;
    const body: unknown = await response.json();
    if (!isEnvelope(body) || !isReadResult(body.data)) return null;
    return body.data;
  } catch {
    return null;
  }
}

export function applyNotificationRead(
  inbox: NotificationInbox,
  result: NotificationReadResult,
): NotificationInbox {
  const notifications = inbox.notifications.map((item) =>
    item.id === result.notification.id ? result.notification : item,
  );
  return {
    unreadCount: Math.max(0, result.unreadCount),
    notifications,
  };
}

export function formatUnreadBadge(count: number): string | null {
  if (!Number.isFinite(count) || count <= 0) return null;
  if (count > 99) return "99+";
  return String(Math.floor(count));
}

export function formatNotificationTime(createdAt: string): string {
  const parsed = new Date(createdAt);
  if (Number.isNaN(parsed.getTime())) {
    return createdAt;
  }
  return parsed.toLocaleString(undefined, {
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function isEnvelope(value: unknown): value is { success: true; data: unknown } {
  if (typeof value !== "object" || value === null) return false;
  return (value as { success?: unknown }).success === true;
}

function isNotificationInbox(value: unknown): value is NotificationInbox {
  if (typeof value !== "object" || value === null) return false;
  const inbox = value as NotificationInbox;
  return (
    typeof inbox.unreadCount === "number" &&
    Number.isFinite(inbox.unreadCount) &&
    Array.isArray(inbox.notifications) &&
    inbox.notifications.every(isNotificationItem)
  );
}

function isReadResult(value: unknown): value is NotificationReadResult {
  if (typeof value !== "object" || value === null) return false;
  const result = value as NotificationReadResult;
  return (
    typeof result.unreadCount === "number" &&
    Number.isFinite(result.unreadCount) &&
    isNotificationItem(result.notification)
  );
}

function isNotificationItem(value: unknown): value is NotificationItem {
  if (typeof value !== "object" || value === null) return false;
  const item = value as NotificationItem;
  return (
    typeof item.id === "number" &&
    typeof item.requestId === "number" &&
    typeof item.message === "string" &&
    typeof item.read === "boolean" &&
    typeof item.createdAt === "string"
  );
}
