package et.clearpath.service;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import et.clearpath.model.CertificateDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CertificatePdfWriterTest {

  @TempDir
  Path directory;

  @Test
  void writesOneSmallPdfWithTheStudentAndBothCalendars() throws Exception {
    CertificatePdfWriter writer = new CertificatePdfWriter(directory, "http://localhost:3000");
    CertificateDetails details = new CertificateDetails(
        "Selam Tesfaye",
        "UGR/1001/16",
        "graduation",
        "2026",
        "CP-2026-AB12CD",
        "2027-01-02T08:30:00");

    Path file = writer.write(details);
    byte[] pdf = Files.readAllBytes(file);
    String text;
    try (PdfReader reader = new PdfReader(pdf)) {
      text = new PdfTextExtractor(reader).getTextFromPage(1);
    }

    assertTrue(new String(pdf, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-"));
    assertTrue(pdf.length < CertificatePdfWriter.MAX_PDF_BYTES);
    assertTrue(text.contains("Selam Tesfaye"));
    assertTrue(text.contains("UGR/1001/16"));
    assertTrue(text.contains("Graduation"));
    assertTrue(text.contains("CP-2026-AB12CD"));
    assertTrue(text.contains("24 Tahsas 2019 E.C. (2 Jan 2027)"));
    assertEquals("http://localhost:3000/verify/CP-2026-AB12CD", writer.verifyUrl(details.verificationCode()));
    assertTrue(text.contains("http://localhost:3000/verify/"));
  }
}
