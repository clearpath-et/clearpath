package et.clearpath.model;

/**
 * Optional JSON body for {@code POST /api/requests/{id}/finalize}.
 */
public final class FinalizeRequestBody {

  private String note;
  private String comment;

  public String getNote() {
    return note;
  }

  public void setNote(String note) {
    this.note = note;
  }

  public String getComment() {
    return comment;
  }

  public void setComment(String comment) {
    this.comment = comment;
  }
}
