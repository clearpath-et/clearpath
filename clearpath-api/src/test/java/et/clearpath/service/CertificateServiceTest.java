package et.clearpath.service;

import et.clearpath.dao.CertificateDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.CertificateDownload;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Department;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CertificateServiceTest {

  private static final CurrentUser OWNER =
      new CurrentUser(7L, "Selam Tesfaye", "STUDENT", new Department(1L, "Computer Science", "CS"), null);
  private static final CurrentUser OTHER_STUDENT =
      new CurrentUser(8L, "Abel Kebede", "STUDENT", new Department(1L, "Computer Science", "CS"), null);
  private static final CurrentUser REGISTRAR =
      new CurrentUser(6L, "Samuel Abebe", "REGISTRAR", null, null);
  private static final CurrentUser STAFF =
      new CurrentUser(2L, "Yonas Alemu", "OFFICE_STAFF", null, null);
  private static final byte[] PDF = "%PDF-1.4 certificate".getBytes(StandardCharsets.US_ASCII);

  @Test
  void ownerDownloadsTheFinishedPdf() {
    CertificateService service = service(OWNER, completedStore());

    CertificateDownload download = service.download("owner-token", "12");

    assertEquals("CP-2026-AB12CD.pdf", download.fileName());
    assertArrayEquals(PDF, download.pdf());
  }

  @Test
  void registrarCanDownloadTheSamePdf() {
    CertificateService service = service(REGISTRAR, completedStore());

    CertificateDownload download = service.download("registrar-token", "12");

    assertEquals("CP-2026-AB12CD.pdf", download.fileName());
    assertArrayEquals(PDF, download.pdf());
  }

  @Test
  void anotherStudentCannotDownloadIt() {
    CertificateService service = service(OTHER_STUDENT, completedStore());

    ApiException error = assertThrows(ApiException.class, () -> service.download("other-token", "12"));

    assertEquals(404, error.getStatus());
    assertEquals(CertificateService.NOT_FOUND, error.getMessage());
  }

  @Test
  void unfinishedRequestHasNoCertificate() {
    FakeStore store = new FakeStore();
    store.certificates.put(12L, new CertificateDao.StoredCertificate(7L, "CP-2026-AB12CD", "IN_PROGRESS"));
    store.pdfs.put("CP-2026-AB12CD", PDF);
    CertificateService service = service(OWNER, store);

    ApiException error = assertThrows(ApiException.class, () -> service.download("owner-token", "12"));

    assertEquals(404, error.getStatus());
  }

  @Test
  void missingPdfIsRebuiltForACompletedRequest() {
    FakeStore store = completedStore();
    store.pdfs.clear();
    CertificateService service = service(OWNER, store);

    CertificateDownload download = service.download("owner-token", "12");

    assertEquals("CP-2026-AB12CD.pdf", download.fileName());
    assertArrayEquals(PDF, download.pdf());
  }

  @Test
  void officeStaffCannotDownload() {
    CertificateService service = service(STAFF, completedStore());

    ApiException error = assertThrows(ApiException.class, () -> service.download("staff-token", "12"));

    assertEquals(403, error.getStatus());
    assertEquals(CertificateService.FORBIDDEN, error.getMessage());
  }

  private static CertificateService service(CurrentUser user, FakeStore store) {
    return new CertificateService(token -> user, store);
  }

  private static FakeStore completedStore() {
    FakeStore store = new FakeStore();
    store.certificates.put(12L, new CertificateDao.StoredCertificate(7L, "CP-2026-AB12CD", "COMPLETED"));
    store.pdfs.put("CP-2026-AB12CD", PDF);
    return store;
  }

  private static final class FakeStore implements CertificateService.CertificateStore {
    private final Map<Long, CertificateDao.StoredCertificate> certificates = new HashMap<>();
    private final Map<String, byte[]> pdfs = new HashMap<>();

    @Override
    public CertificateDao.StoredCertificate findByRequestId(long requestId) {
      return certificates.get(requestId);
    }

    @Override
    public byte[] readPdf(String verificationCode) {
      return pdfs.get(verificationCode);
    }

    @Override
    public byte[] rebuildPdf(long requestId) {
      CertificateDao.StoredCertificate stored = certificates.get(requestId);
      if (stored == null) {
        return null;
      }
      pdfs.put(stored.verificationCode(), PDF);
      return PDF;
    }
  }
}
