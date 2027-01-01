package et.clearpath.model;

import java.util.List;

/**
 * One page of office queue rows, with the total matching the current filters.
 */
public final class OfficeQueuePage {

  private final List<OfficeQueueEntry> items;
  private final int total;
  private final int page;
  private final int pageSize;

  public OfficeQueuePage(List<OfficeQueueEntry> items, int total, int page, int pageSize) {
    this.items = items;
    this.total = total;
    this.page = page;
    this.pageSize = pageSize;
  }

  public List<OfficeQueueEntry> getItems() {
    return items;
  }

  public int getTotal() {
    return total;
  }

  public int getPage() {
    return page;
  }

  public int getPageSize() {
    return pageSize;
  }
}
