package et.clearpath.service;

import et.clearpath.dao.VerifyDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.VerifyResult;
import et.clearpath.util.CertificateCodes;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.util.Locale;

/**
 * Checks a certificate code for anyone, with no login.
 */
public class VerifyService {

  static final String LOAD_ERROR = "Could not check that certificate. Try again.";

  private final CertificateLookup lookup;

  public VerifyService() {
    this.lookup = new VerifyDao()::findByCode;
  }

  VerifyService(CertificateLookup lookup) {
    this.lookup = lookup;
  }

  public VerifyResult verify(String codeText) {
    String code = codeText == null ? "" : codeText.trim().toUpperCase(Locale.ROOT);
    if (!CertificateCodes.isValid(code)) {
      return VerifyResult.invalid();
    }
    try {
      VerifyDao.IssuedCertificate stored = lookup.findByCode(code);
      if (stored == null) {
        return VerifyResult.invalid();
      }
      return VerifyResult.valid(stored.studentName(), stored.issuedAt());
    } catch (SQLException exception) {
      throw new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, LOAD_ERROR);
    }
  }

  @FunctionalInterface
  interface CertificateLookup {
    VerifyDao.IssuedCertificate findByCode(String verificationCode) throws SQLException;
  }
}
