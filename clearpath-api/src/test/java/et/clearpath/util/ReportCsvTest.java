package et.clearpath.util;

import et.clearpath.model.OfficePending;
import et.clearpath.model.ReportSummary;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportCsvTest {

  @Test
  void csvContainsTheSameSummaryAndOfficeCounts() {
    ReportSummary summary = new ReportSummary(
        10,
        5,
        2,
        3,
        List.of(
            new OfficePending(1L, "Library", 3),
            new OfficePending(2L, "Dormitory", 2)));

    String csv = ReportCsv.write(summary);

    assertTrue(csv.startsWith("\uFEFFsection,name,count\r\n"));
    assertTrue(csv.contains("summary,total,10\r\n"));
    assertTrue(csv.contains("summary,pending,5\r\n"));
    assertTrue(csv.contains("summary,rejected,2\r\n"));
    assertTrue(csv.contains("summary,completed,3\r\n"));
    assertTrue(csv.contains("office,Library,3\r\n"));
    assertTrue(csv.contains("office,Dormitory,2\r\n"));
  }

  @Test
  void quotesOfficeNamesThatContainAComma() {
    assertEquals("\"Library, Main\"", ReportCsv.escape("Library, Main"));
  }
}
