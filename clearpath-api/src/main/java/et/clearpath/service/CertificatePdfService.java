package et.clearpath.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import et.clearpath.model.ApiException;
import et.clearpath.model.Certificate;
import et.clearpath.util.AuthUtil;
import jakarta.servlet.http.HttpServletResponse;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Authorizes certificate downloads and renders the certificate PDF with OpenPDF and ZXing.
 */
public class CertificatePdfService {

  private static final Color PRIMARY = new Color(29, 78, 216);
  private static final Color INK = new Color(17, 24, 39);
  private static final Color MUTED = new Color(107, 114, 128);
  private static final Color LINE = new Color(229, 231, 235);
  private static final Color SURFACE_TINT = new Color(243, 244, 246);

  /**
   * Ensures only the student who earned the certificate or a registrar may download it,
   * and only when the underlying clearance request is COMPLETED.
   */
  public void authorizeDownload(AuthUtil.AuthUser actor, Certificate certificate) {
    if (actor == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
    }
    if (certificate == null) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "Certificate not found.");
    }
    boolean isOwner = actor.id() == certificate.getStudentId();
    boolean isRegistrar = "REGISTRAR".equals(actor.role());
    if (!isOwner && !isRegistrar) {
      throw new ApiException(
          HttpServletResponse.SC_FORBIDDEN,
          "You do not have permission to download this certificate.");
    }
    if (!"COMPLETED".equals(certificate.getRequestStatus())) {
      throw new ApiException(
          HttpServletResponse.SC_CONFLICT,
          "Certificate is only available for completed requests.");
    }
  }

  /**
   * Generates a valid PDF document for a completed clearance certificate.
   */
  public byte[] generatePdf(Certificate certificate) {
    if (certificate == null) {
      throw new IllegalArgumentException("certificate must not be null");
    }

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Document document = new Document(PageSize.A4, 48, 48, 48, 48);

    try {
      PdfWriter.getInstance(document, out);
      document.open();

      Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, PRIMARY);
      Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, INK);
      Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 11, MUTED);
      Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, MUTED);
      Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 11, INK);
      Font codeFont = FontFactory.getFont(FontFactory.COURIER_BOLD, 14, PRIMARY);

      Paragraph brand = new Paragraph("CLEARPATH", brandFont);
      brand.setSpacingAfter(4);
      document.add(brand);

      Paragraph title = new Paragraph("Official Clearance Certificate", titleFont);
      title.setSpacingAfter(6);
      document.add(title);

      Paragraph subtitle = new Paragraph(
          "This certifies that the student below has completed all required university clearance steps.",
          subtitleFont);
      subtitle.setSpacingAfter(20);
      document.add(subtitle);

      PdfPTable details = new PdfPTable(2);
      details.setWidthPercentage(100);
      details.setWidths(new float[] {1.2f, 2.3f});
      details.setSpacingAfter(20);

      addRow(details, "Student Name", certificate.getStudentName(), labelFont, valueFont);
      addRow(details, "University ID", certificate.getUniversityId(), labelFont, valueFont);
      addRow(details, "Department", nonEmpty(certificate.getDepartmentName(), "—"), labelFont, valueFont);
      addRow(details, "Clearance Type", formatType(certificate.getRequestType()), labelFont, valueFont);
      addRow(details, "Academic Year", certificate.getAcademicYear(), labelFont, valueFont);
      addRow(details, "Request Status", certificate.getRequestStatus(), labelFont, valueFont);
      addRow(details, "Issued By", nonEmpty(certificate.getIssuerName(), "Registrar"), labelFont, valueFont);
      addRow(details, "Issued At", nonEmpty(certificate.getIssuedAt(), "—"), labelFont, valueFont);
      document.add(details);

      PdfPTable verifyBox = new PdfPTable(2);
      verifyBox.setWidthPercentage(100);
      verifyBox.setWidths(new float[] {2.4f, 1.0f});

      PdfPCell codeCell = new PdfPCell();
      codeCell.setBackgroundColor(SURFACE_TINT);
      codeCell.setBorderColor(LINE);
      codeCell.setPadding(14);
      codeCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
      Paragraph verifyLabel = new Paragraph("VERIFICATION CODE", labelFont);
      verifyLabel.setSpacingAfter(6);
      Paragraph verifyValue = new Paragraph(certificate.getVerificationCode(), codeFont);
      verifyValue.setSpacingAfter(6);
      Paragraph verifyHint = new Paragraph(
          "Verify this code on the ClearPath public verification page.",
          subtitleFont);
      codeCell.addElement(verifyLabel);
      codeCell.addElement(verifyValue);
      codeCell.addElement(verifyHint);
      verifyBox.addCell(codeCell);

      PdfPCell qrCell = new PdfPCell();
      qrCell.setBackgroundColor(Color.WHITE);
      qrCell.setBorderColor(LINE);
      qrCell.setPadding(10);
      qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);
      qrCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
      byte[] qrPng = generateQrPng(certificate.getVerificationCode());
      Image qrImage = Image.getInstance(qrPng);
      qrImage.scaleToFit(96, 96);
      qrImage.setAlignment(Element.ALIGN_CENTER);
      qrCell.addElement(qrImage);
      verifyBox.addCell(qrCell);

      document.add(verifyBox);
      document.close();
      return out.toByteArray();
    } catch (DocumentException | IOException | WriterException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not generate the certificate PDF.");
    }
  }

  private static void addRow(
      PdfPTable table,
      String label,
      String value,
      Font labelFont,
      Font valueFont) {
    PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
    labelCell.setBorder(Rectangle.BOTTOM);
    labelCell.setBorderColor(LINE);
    labelCell.setPaddingTop(8);
    labelCell.setPaddingBottom(8);
    table.addCell(labelCell);

    PdfPCell valueCell = new PdfPCell(new Phrase(value == null ? "" : value, valueFont));
    valueCell.setBorder(Rectangle.BOTTOM);
    valueCell.setBorderColor(LINE);
    valueCell.setPaddingTop(8);
    valueCell.setPaddingBottom(8);
    table.addCell(valueCell);
  }

  private static byte[] generateQrPng(String content) throws WriterException, IOException {
    QRCodeWriter writer = new QRCodeWriter();
    BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, 180, 180);
    ByteArrayOutputStream qrOut = new ByteArrayOutputStream();
    MatrixToImageWriter.writeToStream(matrix, "PNG", qrOut);
    return qrOut.toByteArray();
  }

  private static String formatType(String type) {
    if (type == null || type.isBlank()) {
      return "—";
    }
    return switch (type) {
      case "semester-end" -> "Semester end";
      case "graduation" -> "Graduation";
      case "withdrawal" -> "Withdrawal";
      default -> type;
    };
  }

  private static String nonEmpty(String value, String fallback) {
    return (value == null || value.isBlank()) ? fallback : value;
  }
}
