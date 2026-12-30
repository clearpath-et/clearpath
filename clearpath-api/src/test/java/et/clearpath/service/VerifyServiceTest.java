package et.clearpath.service;

import et.clearpath.dao.VerifyDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.VerifyResult;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerifyServiceTest {

  @Test
  void realCodeReturnsValidNameAndDate() {
    FakeLookup lookup = new FakeLookup();
    lookup.put("CP-2026-AB12CD", "Selam Tesfaye", "2026-12-30T18:00:00");
    VerifyService service = new VerifyService(lookup);

    VerifyResult result = service.verify("cp-2026-ab12cd");

    assertTrue(result.isValid());
    assertEquals("Selam Tesfaye", result.getStudentName());
    assertEquals("2026-12-30T18:00:00", result.getIssuedAt());
  }

  @Test
  void fakeOrNearCodeReturnsInvalidWithoutAName() {
    FakeLookup lookup = new FakeLookup();
    lookup.put("CP-2026-AB12CD", "Selam Tesfaye", "2026-12-30T18:00:00");
    VerifyService service = new VerifyService(lookup);

    VerifyResult fake = service.verify("CP-2026-ZZZZZZ");
    VerifyResult near = service.verify("CP-2026-AB12CE");
    VerifyResult malformed = service.verify("not-a-code");

    assertFalse(fake.isValid());
    assertNull(fake.getStudentName());
    assertNull(fake.getIssuedAt());
    assertFalse(near.isValid());
    assertNull(near.getStudentName());
    assertFalse(malformed.isValid());
  }

  @Test
  void databaseFailureReturns500() {
    VerifyService service = new VerifyService(code -> {
      throw new SQLException("boom");
    });

    ApiException error = assertThrows(ApiException.class, () -> service.verify("CP-2026-AB12CD"));

    assertEquals(500, error.getStatus());
  }

  private static final class FakeLookup implements VerifyService.CertificateLookup {
    private final Map<String, VerifyDao.IssuedCertificate> rows = new HashMap<>();

    void put(String code, String name, String issuedAt) {
      rows.put(code, new VerifyDao.IssuedCertificate(name, issuedAt));
    }

    @Override
    public VerifyDao.IssuedCertificate findByCode(String verificationCode) {
      return rows.get(verificationCode);
    }
  }
}
