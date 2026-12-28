package et.clearpath.servlet;

import et.clearpath.dao.CertificateDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.Certificate;
import et.clearpath.service.CertificatePdfService;
import et.clearpath.util.AuthUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code GET /api/certificates/{id}/pdf} — downloads the certificate PDF for the owning
 * student or a registrar.
 */
@WebServlet(name = "CertificatePdfServlet", urlPatterns = "/api/certificates/*")
public class CertificatePdfServlet extends HttpServlet {

  private static final Pattern PDF_PATH = Pattern.compile("^/(\\d+)/pdf$");

  private final CertificateDao certificateDao = new CertificateDao();
  private final CertificatePdfService pdfService = new CertificatePdfService();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String pathInfo = request.getPathInfo();
    if (pathInfo == null) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "Certificate not found.");
    }
    Matcher matcher = PDF_PATH.matcher(pathInfo);
    if (!matcher.matches()) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "Certificate not found.");
    }

    long certificateId;
    try {
      certificateId = Long.parseLong(matcher.group(1));
    } catch (NumberFormatException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Invalid certificate ID.");
    }
    if (certificateId < 1) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Invalid certificate ID.");
    }

    AuthUtil.AuthUser actor = AuthUtil.requireUser(request);

    Certificate certificate;
    try {
      certificate = certificateDao.findById(certificateId);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not load the certificate.");
    }

    pdfService.authorizeDownload(actor, certificate);
    byte[] pdfBytes = pdfService.generatePdf(certificate);

    String safeCode = certificate.getVerificationCode().replaceAll("[^A-Za-z0-9_-]", "_");
    response.setStatus(HttpServletResponse.SC_OK);
    response.setContentType("application/pdf");
    response.setHeader(
        "Content-Disposition",
        "attachment; filename=\"clearpath-certificate-" + safeCode + ".pdf\"");
    response.setHeader("Cache-Control", "private, no-store");
    response.setContentLength(pdfBytes.length);
    response.getOutputStream().write(pdfBytes);
    response.getOutputStream().flush();
  }
}
