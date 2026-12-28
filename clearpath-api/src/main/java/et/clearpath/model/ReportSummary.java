package et.clearpath.model;

import java.util.List;

/**
 * Payload for {@code GET /api/admin/reports/summary}.
 *
 * <p>{@code total} counts every submitted request. {@code pending}, {@code rejected}, and
 * {@code completed} split those requests by state. Cancelled requests count only in
 * {@code total}. {@code offices} lists how many requests wait at each office.
 */
public final class ReportSummary {

  private final int total;
  private final int pending;
  private final int rejected;
  private final int completed;
  private final List<OfficePending> offices;

  public ReportSummary(
      int total,
      int pending,
      int rejected,
      int completed,
      List<OfficePending> offices) {
    this.total = total;
    this.pending = pending;
    this.rejected = rejected;
    this.completed = completed;
    this.offices = offices == null ? List.of() : List.copyOf(offices);
  }

  public int getTotal() {
    return total;
  }

  public int getPending() {
    return pending;
  }

  public int getRejected() {
    return rejected;
  }

  public int getCompleted() {
    return completed;
  }

  public List<OfficePending> getOffices() {
    return offices;
  }
}
