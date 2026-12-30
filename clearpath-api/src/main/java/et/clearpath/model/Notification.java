package et.clearpath.model;

/**
 * One in-app message for the signed-in user.
 */
public final class Notification {

  private final long id;
  private final long requestId;
  private final String message;
  private final boolean read;
  private final String createdAt;

  public Notification(long id, long requestId, String message, boolean read, String createdAt) {
    this.id = id;
    this.requestId = requestId;
    this.message = message;
    this.read = read;
    this.createdAt = createdAt;
  }

  public long getId() {
    return id;
  }

  public long getRequestId() {
    return requestId;
  }

  public String getMessage() {
    return message;
  }

  public boolean isRead() {
    return read;
  }

  public String getCreatedAt() {
    return createdAt;
  }
}
