package et.clearpath.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EthiopianDateTest {

  @Test
  void knownTahsasDateKeepsMonthAndDay() {
    EthiopianDate converted = EthiopianDate.fromGregorian(LocalDate.of(2027, 1, 2));
    assertEquals(24, converted.getDay());
    assertEquals("Tahsas", converted.getMonthName());
    assertEquals(2019, converted.getYear());
  }

  @Test
  void ethiopianYearStartsOnMeskerem() {
    EthiopianDate converted = EthiopianDate.fromGregorian("2026-09-11");
    assertEquals(1, converted.getDay());
    assertEquals("Meskerem", converted.getMonthName());
    assertEquals(2019, converted.getYear());
  }

  @Test
  void bothCalendarsAreShownTogether() {
    assertEquals(
        "24 Tahsas 2019 E.C. (2 Jan 2027)",
        EthiopianDate.formatBoth(LocalDate.of(2027, 1, 2)));
  }

  @Test
  void certificateDateUsesBothCalendars() {
    assertEquals(
        "24 Tahsas 2019 E.C. (2 Jan 2027)",
        EthiopianDate.formatCertificateDate("2027-01-02T08:30:00"));
  }
}
