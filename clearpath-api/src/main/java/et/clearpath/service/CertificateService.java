package et.clearpath.service;

import et.clearpath.dao.CertificateDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.CertificateDownload;
import et.clearpath.model.CurrentUser;
import et.clearpath.util.CertificateCodes;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

/**
 * Lets the owning student, or the registrar, download a finished certificate.
 */
public class CertificateService {

  static final String NOT_FOUND = "That certificate was not found.";
  static final String FORBIDDEN = "You cannot download this certificate.";
  static final String BAD_ID = "Enter a valid request id.";

  private final SessionLookup sessionLookup;
  private final CertificateStore certificateStore;

  public CertificateService() {
    AuthService authService = new AuthService();
    this.sessionLookup = authService::me;
    this.certificateStore = new DaoStore(new CertificateDao());
  }

  CertificateService(SessionLookup sessionLookup, CertificateStore certificateStore) {
    this.sessionLookup = sessionLookup;
    this.certificateStore = certificateStore;
  }

  public CertificateDownload download(String token, String idText) {
    CurrentUser user = requireUser(token);
    if (!"STUDENT".equals(user.getRole()) && !"REGISTRAR".equals(user.getRole())) {
      throw new ApiException(HttpServletResponse.SC_FORBIDDEN, FORBIDDEN);
    }

    long requestId = parseId(idText);
    try {
      CertificateDao.StoredCertificate stored = certificateStore.findByRequestId(requestId);
      if (stored == null || !"COMPLETED".equals(stored.requestStatus())) {
        throw notFound();
      }
      if ("STUDENT".equals(user.getRole()) && stored.studentId() != user.getId()) {
        throw notFound();
      }
      if (!CertificateCodes.isValid(stored.verificationCode())) {
        throw notFound();
      }
      byte[] pdf = certificateStore.readPdf(stored.verificationCode());
      if (pdf == null || pdf.length < 5) {
        pdf = certificateStore.rebuildPdf(requestId);
      }
      if (pdf == null || pdf.length < 5) {
        throw notFound();
      }
      return new CertificateDownload(stored.verificationCode() + ".pdf", pdf);
    } catch (SQLException | IOException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not download the certificate. Try again.");
    }
  }

  private CurrentUser requireUser(String token) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
    }
    return user;
  }

  private static long parseId(String idText) {
    try {
      long id = Long.parseLong(idText);
      if (id < 1) {
        throw new NumberFormatException("id");
      }
      return id;
    } catch (NumberFormatException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_ID);
    }
  }

  private static ApiException notFound() {
    return new ApiException(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  interface CertificateStore {
    CertificateDao.StoredCertificate findByRequestId(long requestId) throws SQLException;

    byte[] readPdf(String verificationCode) throws IOException;

    byte[] rebuildPdf(long requestId) throws SQLException, IOException;
  }

  private record DaoStore(CertificateDao certificateDao) implements CertificateStore {
    @Override
    public CertificateDao.StoredCertificate findByRequestId(long requestId) throws SQLException {
      return certificateDao.findByRequestId(requestId);
    }

    @Override
    public byte[] readPdf(String verificationCode) throws IOException {
      return certificateDao.readPdf(verificationCode);
    }

    @Override
    public byte[] rebuildPdf(long requestId) throws SQLException, IOException {
      return certificateDao.rebuildPdf(requestId);
    }
  }
}
