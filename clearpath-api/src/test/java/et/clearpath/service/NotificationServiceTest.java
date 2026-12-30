package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Department;
import et.clearpath.model.Notification;
import et.clearpath.model.NotificationInbox;
import et.clearpath.model.NotificationReadResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationServiceTest {

  private static final CurrentUser OWNER =
      new CurrentUser(7L, "Selam Tesfaye", "STUDENT", new Department(1L, "Computer Science", "CS"), null);
  private static final CurrentUser OTHER =
      new CurrentUser(8L, "Abel Kebede", "STUDENT", new Department(1L, "Computer Science", "CS"), null);

  @Test
  void listsOnlyTheSignedInUsersInboxAndUnreadCount() {
    FakeStore store = new FakeStore();
    store.add(7L, unread(11L, "Library rejected your clearance: Unreturned item"));
    store.add(8L, unread(12L, "Dormitory approved your clearance."));
    NotificationService service = service(OWNER, store);

    NotificationInbox inbox = service.list("owner-token");

    assertEquals(1, inbox.getUnreadCount());
    assertEquals(1, inbox.getNotifications().size());
    assertEquals(11L, inbox.getNotifications().get(0).getId());
    assertFalse(inbox.getNotifications().get(0).isRead());
  }

  @Test
  void ownerCanMarkTheirNotificationRead() {
    FakeStore store = new FakeStore();
    store.add(7L, unread(11L, "Library rejected your clearance: Unreturned item"));
    NotificationService service = service(OWNER, store);

    NotificationReadResult result = service.markRead("owner-token", "11");

    assertTrue(result.getNotification().isRead());
    assertEquals(0, result.getUnreadCount());
  }

  @Test
  void anotherUserCannotMarkSomeoneElsesNotificationRead() {
    FakeStore store = new FakeStore();
    store.add(7L, unread(11L, "Library rejected your clearance: Unreturned item"));
    NotificationService service = service(OTHER, store);

    ApiException error = assertThrows(ApiException.class, () -> service.markRead("other-token", "11"));

    assertEquals(404, error.getStatus());
    assertEquals(NotificationService.NOT_FOUND, error.getMessage());
    assertFalse(store.byId.get(11L).isRead());
  }

  @Test
  void missingLoginCannotListNotifications() {
    NotificationService service = new NotificationService(token -> null, new FakeStore());

    ApiException error = assertThrows(ApiException.class, () -> service.list(null));

    assertEquals(401, error.getStatus());
  }

  private static NotificationService service(CurrentUser user, FakeStore store) {
    return new NotificationService(token -> user, store);
  }

  private static Notification unread(long id, String message) {
    return new Notification(id, 4L, message, false, "2026-12-30T18:00:00");
  }

  private static final class FakeStore implements NotificationService.NotificationStore {
    private final Map<Long, List<Notification>> byUser = new HashMap<>();
    private final Map<Long, Notification> byId = new HashMap<>();
    private final Map<Long, Long> owners = new HashMap<>();

    void add(long userId, Notification notification) {
      byUser.computeIfAbsent(userId, key -> new ArrayList<>()).add(notification);
      byId.put(notification.getId(), notification);
      owners.put(notification.getId(), userId);
    }

    @Override
    public List<Notification> listForUser(long userId) {
      return List.copyOf(byUser.getOrDefault(userId, List.of()));
    }

    @Override
    public int countUnread(long userId) {
      int count = 0;
      for (Notification notification : byUser.getOrDefault(userId, List.of())) {
        if (!notification.isRead()) {
          count++;
        }
      }
      return count;
    }

    @Override
    public Notification markRead(long notificationId, long userId) {
      Long owner = owners.get(notificationId);
      if (owner == null || owner != userId) {
        return null;
      }
      Notification current = byId.get(notificationId);
      Notification updated = new Notification(
          current.getId(),
          current.getRequestId(),
          current.getMessage(),
          true,
          current.getCreatedAt());
      byId.put(notificationId, updated);
      List<Notification> inbox = byUser.get(userId);
      for (int i = 0; i < inbox.size(); i++) {
        if (inbox.get(i).getId() == notificationId) {
          inbox.set(i, updated);
        }
      }
      return updated;
    }
  }
}
