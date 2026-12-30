package et.clearpath.model;

import java.util.List;

/**
 * Payload for {@code GET /api/notifications}.
 */
public final class NotificationInbox {

  private final int unreadCount;
  private final List<Notification> notifications;

  public NotificationInbox(int unreadCount, List<Notification> notifications) {
    this.unreadCount = unreadCount;
    this.notifications = notifications == null ? List.of() : List.copyOf(notifications);
  }

  public int getUnreadCount() {
    return unreadCount;
  }

  public List<Notification> getNotifications() {
    return notifications;
  }
}
