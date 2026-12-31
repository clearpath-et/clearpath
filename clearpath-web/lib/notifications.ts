export const NOTIFICATION_POLL_MS = 20_000;

export type InboxItem = {
  id: number;
  requestId: number;
  message: string;
  read: boolean;
  createdAt: string | null;
};

export type Inbox = {
  unreadCount: number;
  notifications: InboxItem[];
};

export type InboxOutcome =
  | { ok: true; inbox: Inbox }
  | { ok: false; message: string };

export type ReadOutcome =
  | { ok: true; item: InboxItem; unreadCount: number }
  | { ok: false; message: string };

export function unreadBadgeLabel(count: number): string | null {
  if (!Number.isFinite(count) || count <= 0) return null;
  if (count > 9) return "9+";
  return String(Math.floor(count));
}

export function notificationsPath(): string {
  return "/api/notifications";
}

export function notificationReadPath(id: number): string {
  return `/api/notifications/${id}/read`;
}

export async function loadInbox(fetchImpl: typeof fetch = fetch): Promise<InboxOutcome> {
  try {
    const response = await fetchImpl(notificationsPath(), {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await readJson(response);
    if (!response.ok) {
      return { ok: false, message: errorMessage(body, "Could not load notifications. Try again.") };
    }
    const inbox = readInbox(body);
    if (!inbox) {
      return { ok: false, message: "Could not read the notification list. Try again." };
    }
    return { ok: true, inbox };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

export async function markNotificationRead(
  id: number,
  fetchImpl: typeof fetch = fetch,
): Promise<ReadOutcome> {
  try {
    const response = await fetchImpl(notificationReadPath(id), {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
    const body: unknown = await readJson(response);
    if (!response.ok) {
      return { ok: false, message: errorMessage(body, "Could not mark that message as read.") };
    }
    const data = readRecord(readSuccessData(body));
    const item = data ? readItem(data.notification) : null;
    const unreadCount = data && isCount(data.unreadCount) ? data.unreadCount : null;
    if (!item || unreadCount === null) {
      return { ok: false, message: "Could not mark that message as read." };
    }
    return { ok: true, item, unreadCount };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

export function applyRead(inbox: Inbox, item: InboxItem, unreadCount: number): Inbox {
  return {
    unreadCount,
    notifications: inbox.notifications.map((current) => (current.id === item.id ? item : current)),
  };
}

function readInbox(body: unknown): Inbox | null {
  const data = readRecord(readSuccessData(body));
  if (!data || !isCount(data.unreadCount) || !Array.isArray(data.notifications)) return null;
  const notifications = data.notifications.map(readItem);
  if (notifications.some((item) => item === null)) return null;
  return {
    unreadCount: data.unreadCount,
    notifications: notifications as InboxItem[],
  };
}

function readItem(value: unknown): InboxItem | null {
  const item = readRecord(value);
  if (!item) return null;
  if (!isId(item.id) || !isId(item.requestId) || typeof item.message !== "string") return null;
  if (typeof item.read !== "boolean") return null;
  return {
    id: item.id,
    requestId: item.requestId,
    message: item.message,
    read: item.read,
    createdAt: typeof item.createdAt === "string" ? item.createdAt : null,
  };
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

function isCount(value: unknown): value is number {
  return typeof value === "number" && Number.isFinite(value) && value >= 0;
}

async function readJson(response: Response): Promise<unknown> {
  try {
    return await response.json();
  } catch {
    return null;
  }
}
