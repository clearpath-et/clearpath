import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  applyRead,
  notificationReadPath,
  notificationsPath,
  unreadBadgeLabel,
} from "./notifications.ts";

describe("notification inbox", () => {
  it("hides the badge when nothing is unread", () => {
    assert.equal(unreadBadgeLabel(0), null);
    assert.equal(unreadBadgeLabel(3), "3");
    assert.equal(unreadBadgeLabel(12), "9+");
  });

  it("asks the signed-in notification APIs", () => {
    assert.equal(notificationsPath(), "/api/notifications");
    assert.equal(notificationReadPath(11), "/api/notifications/11/read");
  });

  it("clears one unread item after it is opened", () => {
    const next = applyRead(
      {
        unreadCount: 2,
        notifications: [
          {
            id: 11,
            requestId: 4,
            message: "Library rejected your clearance: Unreturned item",
            read: false,
            createdAt: "2026-12-30T18:00:00",
          },
          {
            id: 12,
            requestId: 4,
            message: "Dormitory approved your clearance.",
            read: false,
            createdAt: "2026-12-30T18:05:00",
          },
        ],
      },
      {
        id: 11,
        requestId: 4,
        message: "Library rejected your clearance: Unreturned item",
        read: true,
        createdAt: "2026-12-30T18:00:00",
      },
      1,
    );
    assert.equal(next.unreadCount, 1);
    assert.equal(next.notifications[0]?.read, true);
    assert.equal(next.notifications[1]?.read, false);
  });
});
