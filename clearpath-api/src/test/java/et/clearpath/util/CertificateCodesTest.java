package et.clearpath.util;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CertificateCodesTest {

  @Test
  void codesUseTheYearAndNeverRepeat() {
    Set<String> codes = new HashSet<>();
    for (int index = 0; index < 200; index++) {
      String code = CertificateCodes.next("2026");
      assertTrue(CertificateCodes.isValid(code));
      assertTrue(code.startsWith("CP-2026-"));
      assertTrue(codes.add(code));
    }
    assertEquals("certificates/CP-2026-AB12CD.pdf", CertificateCodes.filePath("CP-2026-AB12CD"));
  }

  @Test
  void rejectsABlankYearAndAShortCode() {
    assertThrows(IllegalArgumentException.class, () -> CertificateCodes.next("26"));
    assertFalse(CertificateCodes.isValid("CP-2026-ABC"));
    assertTrue(CertificateCodes.isValid("CP-2026-AB12CD"));
  }
}
