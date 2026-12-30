package et.clearpath.servlet;

import et.clearpath.model.ApiException;
import et.clearpath.model.CertificateDownload;
import et.clearpath.service.CertificateService;
import et.clearpath.util.AuthCookie;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/certificates/{id}/pdf}. {@code id} is the clearance request id.
 */
@WebServlet(name = "CertificateServlet", urlPatterns = "/api/certificates/*")
public class CertificateServlet extends HttpServlet {

  private final CertificateService certificateService;

  public CertificateServlet() {
    this(new CertificateService());
  }

  CertificateServlet(CertificateService certificateService) {
    this.certificateService = certificateService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String requestId = requestIdFrom(request.getPathInfo());
    CertificateDownload download =
        certificateService.download(AuthCookie.read(request), requestId);

    response.setStatus(HttpServletResponse.SC_OK);
    response.setHeader("Cache-Control", "no-store");
    response.setContentType("application/pdf");
    response.setHeader(
        "Content-Disposition",
        "attachment; filename=\"" + download.fileName() + "\"");
    response.setContentLength(download.pdf().length);
    response.getOutputStream().write(download.pdf());
  }

  static String requestIdFrom(String extra) {
    if (extra == null || extra.isBlank()) {
      throw notFound();
    }
    String clean = extra.startsWith("/") ? extra.substring(1) : extra;
    if (clean.endsWith("/")) {
      clean = clean.substring(0, clean.length() - 1);
    }
    String[] parts = clean.split("/");
    if (parts.length != 2 || parts[0].isBlank() || !"pdf".equals(parts[1])) {
      throw notFound();
    }
    return parts[0];
  }

  private static ApiException notFound() {
    return new ApiException(
        HttpServletResponse.SC_NOT_FOUND, "That certificate was not found.");
  }
}
