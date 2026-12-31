import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  applyNotificationRead,
  formatNotificationTime,
  formatUnreadBadge,
  loadNotifications,
  markNotificationRead,
  type NotificationInbox,
} from "./notifications.ts";

describe("formatUnreadBadge", () => {
  it("hides zero and negative counts and caps over 99", () => {
    assert.equal(formatUnreadBadge(0), null);
    assert.equal(formatUnreadBadge(-2), null);
    assert.equal(formatUnreadBadge(3), "3");
    assert.equal(formatUnreadBadge(99), "99");
    assert.equal(formatUnreadBadge(120), "99+");
  });
});

describe("applyNotificationRead", () => {
  it("marks the opened notification read and updates unreadCount", () => {
    const initial: NotificationInbox = {
      unreadCount: 2,
      notifications: [
        {
          id: 10,
          requestId: 5,
          message: "Library rejected your clearance: unpaid fine",
          read: false,
          createdAt: "2026-12-30T10:00:00Z",
        },
        {
          id: 9,
          requestId: 5,
          message: "Dormitory approved your clearance.",
          read: false,
          createdAt: "2026-12-30T09:00:00Z",
        },
      ],
    };

    const next = applyNotificationRead(initial, {
      notification: { ...initial.notifications[0], read: true },
      unreadCount: 1,
    });

    assert.equal(next.unreadCount, 1);
    assert.equal(next.notifications[0].read, true);
    assert.equal(next.notifications[1].read, false);
  });
});

describe("formatNotificationTime", () => {
  it("returns the raw string when date is invalid", () => {
    assert.equal(formatNotificationTime("not-a-date"), "not-a-date");
  });
});

describe("notifications API client", () => {
  it("loads inbox and marks a notification read", async () => {
    const origFetch = globalThis.fetch;
    try {
      globalThis.fetch = async (input) => {
        const url = String(input);
        if (url === "/api/notifications") {
          return new Response(
            JSON.stringify({
              success: true,
              data: {
                unreadCount: 1,
                notifications: [
                  {
                    id: 11,
                    requestId: 7,
                    message: "Library rejected your clearance: Return overdue book.",
                    read: false,
                    createdAt: "2026-12-30T12:00:00Z",
                  },
                ],
              },
            }),
            { status: 200, headers: { "Content-Type": "application/json" } },
          );
        }
        return new Response(
          JSON.stringify({
            success: true,
            data: {
              unreadCount: 0,
              notification: {
                id: 11,
                requestId: 7,
                message: "Library rejected your clearance: Return overdue book.",
                read: true,
                createdAt: "2026-12-30T12:00:00Z",
              },
            },
          }),
          { status: 200, headers: { "Content-Type": "application/json" } },
        );
      };

      const inbox = await loadNotifications();
      assert.ok(inbox);
      assert.equal(inbox.unreadCount, 1);
      assert.equal(inbox.notifications.length, 1);

      const readResult = await markNotificationRead(11);
      assert.ok(readResult);
      assert.equal(readResult.unreadCount, 0);
      assert.equal(readResult.notification.read, true);
    } finally {
      globalThis.fetch = origFetch;
    }
  });
});
