package et.clearpath.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Converts a Gregorian date to the Ethiopian calendar used on campus.
 */
public final class EthiopianDate {

  private static final String[] ETHIOPIAN_MONTHS = {
      "Meskerem", "Tikimt", "Hidar", "Tahsas", "Tir", "Yekatit",
      "Megabit", "Miyazia", "Ginbot", "Sene", "Hamle", "Nehase", "Pagume"
  };

  private static final String[] GREGORIAN_MONTHS = {
      "Jan", "Feb", "Mar", "Apr", "May", "Jun",
      "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
  };

  private final int year;
  private final int month;
  private final int day;

  private EthiopianDate(int year, int month, int day) {
    this.year = year;
    this.month = month;
    this.day = day;
  }

  public int getYear() {
    return year;
  }

  public int getMonth() {
    return month;
  }

  public int getDay() {
    return day;
  }

  public String getMonthName() {
    return ETHIOPIAN_MONTHS[month - 1];
  }

  public static EthiopianDate fromGregorian(LocalDate gregorian) {
    int newYearDay = ethiopianNewYearDay(gregorian.getYear());
    boolean onOrAfterNewYear =
        gregorian.getMonthValue() > 9
            || (gregorian.getMonthValue() == 9 && gregorian.getDayOfMonth() >= newYearDay);

    int ethiopianYear = onOrAfterNewYear ? gregorian.getYear() - 7 : gregorian.getYear() - 8;
    int startYear = onOrAfterNewYear ? gregorian.getYear() : gregorian.getYear() - 1;
    LocalDate start = LocalDate.of(startYear, 9, ethiopianNewYearDay(startYear));
    int days = (int) ChronoUnit.DAYS.between(start, gregorian);
    int month = days / 30 + 1;
    int day = days % 30 + 1;
    return new EthiopianDate(ethiopianYear, month, day);
  }

  public static EthiopianDate fromGregorian(String value) {
    LocalDate gregorian = parseGregorian(value);
    if (gregorian == null) {
      throw new IllegalArgumentException("Enter a valid Gregorian date.");
    }
    return fromGregorian(gregorian);
  }

  public static String formatBoth(LocalDate gregorian) {
    EthiopianDate ethiopian = fromGregorian(gregorian);
    return ethiopian.day + " " + ethiopian.getMonthName() + " " + ethiopian.year + " E.C. ("
        + gregorian.getDayOfMonth() + " " + GREGORIAN_MONTHS[gregorian.getMonthValue() - 1]
        + " " + gregorian.getYear() + ")";
  }

  public static String formatBoth(String value) {
    LocalDate gregorian = parseGregorian(value);
    if (gregorian == null) {
      throw new IllegalArgumentException("Enter a valid Gregorian date.");
    }
    return formatBoth(gregorian);
  }

  public static String formatCertificateDate(LocalDate issuedAt) {
    return formatBoth(issuedAt);
  }

  public static String formatCertificateDate(String issuedAt) {
    return formatBoth(issuedAt);
  }

  static int ethiopianNewYearDay(int gregorianYear) {
    return isGregorianLeapYear(gregorianYear + 1) ? 12 : 11;
  }

  private static boolean isGregorianLeapYear(int year) {
    return (year % 4 == 0 && year % 100 != 0) || year % 400 == 0;
  }

  private static LocalDate parseGregorian(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    String text = value.trim();
    if (text.length() >= 10) {
      text = text.substring(0, 10);
    }
    try {
      return LocalDate.parse(text);
    } catch (DateTimeParseException exception) {
      return null;
    }
  }
}
