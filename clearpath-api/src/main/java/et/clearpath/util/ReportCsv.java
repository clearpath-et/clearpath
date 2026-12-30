package et.clearpath.util;

import et.clearpath.model.OfficePending;
import et.clearpath.model.ReportSummary;

/**
 * Writes the report summary as CSV that Excel can open.
 */
public final class ReportCsv {

  private ReportCsv() {
  }

  public static String write(ReportSummary summary) {
    StringBuilder csv = new StringBuilder();
    csv.append('\uFEFF');
    csv.append("section,name,count\r\n");
    append(csv, "summary", "total", summary.getTotal());
    append(csv, "summary", "pending", summary.getPending());
    append(csv, "summary", "rejected", summary.getRejected());
    append(csv, "summary", "completed", summary.getCompleted());
    for (OfficePending office : summary.getOffices()) {
      append(csv, "office", office.getName(), office.getPending());
    }
    return csv.toString();
  }

  private static void append(StringBuilder csv, String section, String name, int count) {
    csv.append(escape(section))
        .append(',')
        .append(escape(name))
        .append(',')
        .append(count)
        .append("\r\n");
  }

  static String escape(String value) {
    String text = value == null ? "" : value;
    if (text.indexOf(',') >= 0 || text.indexOf('"') >= 0 || text.indexOf('\n') >= 0
        || text.indexOf('\r') >= 0) {
      return '"' + text.replace("\"", "\"\"") + '"';
    }
    return text;
  }
}
