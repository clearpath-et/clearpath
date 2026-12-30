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
import et.clearpath.model.CertificateDetails;
import et.clearpath.util.CertificateCodes;
import et.clearpath.util.EthiopianDate;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes a small one-page clearance certificate with OpenPDF and a ZXing QR code.
 */
public class CertificatePdfWriter {

  static final int MAX_PDF_BYTES = 150_000;

  private static final Color PRIMARY = new Color(29, 78, 216);
  private static final Color INK = new Color(17, 24, 39);
  private static final Color MUTED = new Color(107, 114, 128);
  private static final Color LINE = new Color(229, 231, 235);
  private static final Color PAPER = new Color(248, 250, 252);

  private final Path directory;
  private final String webOrigin;

  public CertificatePdfWriter(Path directory, String webOrigin) {
    this.directory = directory;
    this.webOrigin = trimSlash(webOrigin == null || webOrigin.isBlank()
        ? "http://localhost:3000"
        : webOrigin.trim());
  }

  public static CertificatePdfWriter fromEnvironment() {
    String configured = System.getenv("CLEARPATH_CERT_DIR");
    Path directory = configured == null || configured.isBlank()
        ? Path.of(System.getProperty("java.io.tmpdir"), "clearpath-certificates")
        : Path.of(configured.trim());
    return new CertificatePdfWriter(directory, System.getenv("CLEARPATH_WEB_ORIGIN"));
  }

  public Path write(CertificateDetails details) throws IOException {
    byte[] pdf = render(details);
    if (pdf.length > MAX_PDF_BYTES) {
      throw new IOException("Certificate PDF is too large to download on mobile data.");
    }
    Files.createDirectories(directory);
    Path file = directory.resolve(details.verificationCode() + ".pdf");
    Files.write(file, pdf);
    return file;
  }

  public byte[] render(CertificateDetails details) throws IOException {
    if (details == null || !CertificateCodes.isValid(details.verificationCode())) {
      throw new IOException("Certificate details are incomplete.");
    }

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Document document = new Document(PageSize.A4, 48, 48, 46, 46);
    try {
      PdfWriter.getInstance(document, out);
      document.open();

      Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, PRIMARY);
      Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, INK);
      Font nameFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, INK);
      Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 11, MUTED);
      Font labelFont = FontFactory.getFont(FontFactory.HELVETICA, 9, MUTED);
      Font valueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, INK);
      Font codeFont = FontFactory.getFont(FontFactory.COURIER_BOLD, 13, PRIMARY);

      Paragraph brand = new Paragraph("ClearPath", brandFont);
      brand.setSpacingAfter(10);
      document.add(brand);

      Paragraph title = new Paragraph("Clearance certificate", titleFont);
      title.setSpacingAfter(6);
      document.add(title);

      Paragraph lead = new Paragraph(
          "This certifies that the student named below finished every required office step.",
          bodyFont);
      lead.setSpacingAfter(18);
      document.add(lead);

      Paragraph name = new Paragraph(safe(details.studentName()), nameFont);
      name.setSpacingAfter(14);
      document.add(name);

      PdfPTable detailsTable = new PdfPTable(2);
      detailsTable.setWidthPercentage(100);
      detailsTable.setWidths(new float[] {1.15f, 2.2f});
      detailsTable.setSpacingAfter(18);
      addRow(detailsTable, "University ID", details.universityId(), labelFont, valueFont);
      addRow(detailsTable, "Request type", typeLabel(details.requestType()), labelFont, valueFont);
      addRow(detailsTable, "Academic year", details.academicYear(), labelFont, valueFont);
      addRow(
          detailsTable,
          "Issue date",
          EthiopianDate.formatCertificateDate(details.issuedAt()),
          labelFont,
          valueFont);
      document.add(detailsTable);

      PdfPTable verify = new PdfPTable(2);
      verify.setWidthPercentage(100);
      verify.setWidths(new float[] {2.3f, 1f});

      PdfPCell codeCell = new PdfPCell();
      codeCell.setBackgroundColor(PAPER);
      codeCell.setBorderColor(LINE);
      codeCell.setPadding(14);
      codeCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
      Paragraph codeLabel = new Paragraph("Verification code", labelFont);
      codeLabel.setSpacingAfter(6);
      Paragraph codeValue = new Paragraph(details.verificationCode(), codeFont);
      codeValue.setSpacingAfter(8);
      Paragraph hint = new Paragraph(
          "Scan the QR code, or open " + verifyUrl(details.verificationCode()) + ".",
          bodyFont);
      codeCell.addElement(codeLabel);
      codeCell.addElement(codeValue);
      codeCell.addElement(hint);
      verify.addCell(codeCell);

      PdfPCell qrCell = new PdfPCell();
      qrCell.setBorderColor(LINE);
      qrCell.setPadding(10);
      qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);
      qrCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
      Image qr = Image.getInstance(qrPng(verifyUrl(details.verificationCode())));
      qr.scaleToFit(108, 108);
      qr.setAlignment(Element.ALIGN_CENTER);
      qrCell.addElement(qr);
      verify.addCell(qrCell);
      document.add(verify);

      document.close();
      return out.toByteArray();
    } catch (DocumentException | WriterException exception) {
      throw new IOException("Could not build the certificate PDF.", exception);
    }
  }

  public String verifyUrl(String code) {
    return webOrigin + "/verify/" + code;
  }

  public Path directory() {
    return directory;
  }

  private static void addRow(
      PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
    PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
    labelCell.setBorder(Rectangle.BOTTOM);
    labelCell.setBorderColor(LINE);
    labelCell.setPaddingTop(8);
    labelCell.setPaddingBottom(8);
    table.addCell(labelCell);

    PdfPCell valueCell = new PdfPCell(new Phrase(safe(value), valueFont));
    valueCell.setBorder(Rectangle.BOTTOM);
    valueCell.setBorderColor(LINE);
    valueCell.setPaddingTop(8);
    valueCell.setPaddingBottom(8);
    table.addCell(valueCell);
  }

  private static byte[] qrPng(String content) throws WriterException, IOException {
    BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 180, 180);
    ByteArrayOutputStream qrOut = new ByteArrayOutputStream();
    MatrixToImageWriter.writeToStream(matrix, "PNG", qrOut);
    return qrOut.toByteArray();
  }

  static String typeLabel(String type) {
    if (type == null) {
      return "";
    }
    return switch (type) {
      case "semester-end" -> "Semester end";
      case "graduation" -> "Graduation";
      case "withdrawal" -> "Withdrawal";
      default -> type;
    };
  }

  private static String safe(String value) {
    return value == null ? "" : value;
  }

  private static String trimSlash(String origin) {
    return origin.endsWith("/") ? origin.substring(0, origin.length() - 1) : origin;
  }
}
