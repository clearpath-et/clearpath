package et.clearpath.util;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Builds the public certificate codes printed on each PDF, such as {@code CP-2026-AB12CD}.
 */
public final class CertificateCodes {

  static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  static final int RANDOM_LENGTH = 6;
  private static final Pattern CODE = Pattern.compile("^CP-20\\d{2}-[A-Z0-9]{6}$");
  private static final SecureRandom RANDOM = new SecureRandom();

  private CertificateCodes() {
  }

  public static String next(String academicYear) {
    String year = academicYear == null ? "" : academicYear.trim();
    if (!year.matches("20\\d{2}")) {
      throw new IllegalArgumentException("Academic year must be four digits, like 2026.");
    }
    StringBuilder suffix = new StringBuilder(RANDOM_LENGTH);
    for (int index = 0; index < RANDOM_LENGTH; index++) {
      suffix.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
    }
    return "CP-" + year + "-" + suffix;
  }

  public static boolean isValid(String code) {
    return code != null && CODE.matcher(code.trim().toUpperCase(Locale.ROOT)).matches();
  }

  public static String filePath(String code) {
    return "certificates/" + code + ".pdf";
  }
}
