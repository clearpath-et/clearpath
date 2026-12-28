package et.clearpath.service;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import et.clearpath.model.ApiException;
import et.clearpath.model.Certificate;
import et.clearpath.util.AuthUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CertificatePdfServiceTest {

  private final CertificatePdfService service = new CertificatePdfService();

  private static Certificate completedCertificate() {
    return new Certificate(
        10L,
        42L,
        7L,
        "Selam Tesfaye",
        "UGR/1001/16",
        "Computer Science",
        "graduation",
        "2026",
        "COMPLETED",
        "CP-2026-9X4K2M",
        "/certificates/CP-2026-9X4K2M.pdf",
        6L,
        "Samuel Abebe",
        "2026-12-12T10:30:00");
  }

  @Test
  void ownerDownloadsReadablePdf() throws Exception {
    AuthUtil.AuthUser owner = new AuthUtil.AuthUser(7L, "UGR/1001/16", "STUDENT", "Selam Tesfaye");
    Certificate cert = completedCertificate();

    service.authorizeDownload(owner, cert);
    byte[] pdfBytes = service.generatePdf(cert);

    assertTrue(pdfBytes.length > 500);
    String header = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
    assertEquals("%PDF-", header);

    try (PdfReader reader = new PdfReader(pdfBytes)) {
      assertTrue(reader.getNumberOfPages() >= 1);
      String text = new PdfTextExtractor(reader).getTextFromPage(1);
      assertTrue(text.contains("Selam Tesfaye"));
      assertTrue(text.contains("UGR/1001/16"));
      assertTrue(text.contains("CP-2026-9X4K2M"));
    }
  }

  @Test
  void registrarCanAlsoDownloadCertificate() {
    AuthUtil.AuthUser registrar = new AuthUtil.AuthUser(6L, "REG/0001", "REGISTRAR", "Samuel Abebe");
    service.authorizeDownload(registrar, completedCertificate());
  }

  @Test
  void anotherStudentCannotDownloadCertificate() {
    AuthUtil.AuthUser otherStudent = new AuthUtil.AuthUser(8L, "UGR/1002/16", "STUDENT", "Abel Kebede");
    ApiException error = assertThrows(
        ApiException.class,
        () -> service.authorizeDownload(otherStudent, completedCertificate()));
    assertEquals(HttpServletResponse.SC_FORBIDDEN, error.getStatus());
  }

  @Test
  void unauthenticatedUserIsRejected() {
    ApiException error = assertThrows(
        ApiException.class,
        () -> service.authorizeDownload(null, completedCertificate()));
    assertEquals(HttpServletResponse.SC_UNAUTHORIZED, error.getStatus());
  }

  @Test
  void incompleteRequestCannotBeDownloaded() {
    AuthUtil.AuthUser owner = new AuthUtil.AuthUser(7L, "UGR/1001/16", "STUDENT", "Selam Tesfaye");
    Certificate incomplete = new Certificate(
        10L,
        42L,
        7L,
        "Selam Tesfaye",
        "UGR/1001/16",
        "Computer Science",
        "graduation",
        "2026",
        "IN_PROGRESS",
        "CP-2026-9X4K2M",
        "/certificates/CP-2026-9X4K2M.pdf",
        6L,
        "Samuel Abebe",
        "2026-12-12T10:30:00");

    ApiException error = assertThrows(
        ApiException.class,
        () -> service.authorizeDownload(owner, incomplete));
    assertEquals(HttpServletResponse.SC_CONFLICT, error.getStatus());
  }
}
