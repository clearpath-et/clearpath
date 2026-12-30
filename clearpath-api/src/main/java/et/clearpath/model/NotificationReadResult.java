package et.clearpath.model;

/**
 * Payload for {@code POST /api/notifications/{id}/read}.
 */
public final class NotificationReadResult {

  private final Notification notification;
  private final int unreadCount;

  public NotificationReadResult(Notification notification, int unreadCount) {
    this.notification = notification;
    this.unreadCount = unreadCount;
  }

  public Notification getNotification() {
    return notification;
  }

  public int getUnreadCount() {
    return unreadCount;
  }
}
