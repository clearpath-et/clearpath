package et.clearpath.service;

import et.clearpath.dao.NotificationDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Notification;
import et.clearpath.model.NotificationInbox;
import et.clearpath.model.NotificationReadResult;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.util.List;

/**
 * Lists the signed-in user's notifications and marks one of theirs as read.
 */
public class NotificationService {

  static final String UNAUTHORIZED = "Sign in to continue.";
  static final String BAD_ID = "Enter a valid notification id.";
  static final String NOT_FOUND = "That notification was not found.";
  static final String LOAD_ERROR = "Could not load notifications. Try again.";
  static final String SAVE_ERROR = "Could not mark the notification as read. Try again.";

  private final SessionLookup sessionLookup;
  private final NotificationStore store;

  public NotificationService() {
    AuthService authService = new AuthService();
    this.sessionLookup = authService::me;
    this.store = new DaoStore(new NotificationDao());
  }

  NotificationService(SessionLookup sessionLookup, NotificationStore store) {
    this.sessionLookup = sessionLookup;
    this.store = store;
  }

  public NotificationInbox list(String token) {
    CurrentUser user = requireUser(token);
    try {
      return new NotificationInbox(store.countUnread(user.getId()), store.listForUser(user.getId()));
    } catch (SQLException exception) {
      throw new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, LOAD_ERROR);
    }
  }

  public NotificationReadResult markRead(String token, String idText) {
    CurrentUser user = requireUser(token);
    long notificationId = parseId(idText);
    try {
      Notification updated = store.markRead(notificationId, user.getId());
      if (updated == null) {
        throw new ApiException(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
      }
      return new NotificationReadResult(updated, store.countUnread(user.getId()));
    } catch (SQLException exception) {
      throw new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, SAVE_ERROR);
    }
  }

  private CurrentUser requireUser(String token) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, UNAUTHORIZED);
    }
    return user;
  }

  private static long parseId(String idText) {
    try {
      long id = Long.parseLong(idText);
      if (id < 1) {
        throw new NumberFormatException("id");
      }
      return id;
    } catch (NumberFormatException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_ID);
    }
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  interface NotificationStore {
    List<Notification> listForUser(long userId) throws SQLException;

    int countUnread(long userId) throws SQLException;

    Notification markRead(long notificationId, long userId) throws SQLException;
  }

  private record DaoStore(NotificationDao dao) implements NotificationStore {
    @Override
    public List<Notification> listForUser(long userId) throws SQLException {
      return dao.listForUser(userId);
    }

    @Override
    public int countUnread(long userId) throws SQLException {
      return dao.countUnread(userId);
    }

    @Override
    public Notification markRead(long notificationId, long userId) throws SQLException {
      return dao.markRead(notificationId, userId);
    }
  }
}
