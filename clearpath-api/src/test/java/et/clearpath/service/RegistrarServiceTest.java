package et.clearpath.service;

import et.clearpath.dao.RegistrarDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.FinalizeRequestBody;
import et.clearpath.model.FinalizeResult;
import et.clearpath.model.Office;
import et.clearpath.model.RegistrarQueueItem;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RegistrarServiceTest {

  private static final CurrentUser REGISTRAR = new CurrentUser(
      6L, "Samuel Abebe", "REGISTRAR", null, new Office(5L, "Registrar", "REGISTRAR"));

  private static final RegistrarQueueItem READY_ITEM = new RegistrarQueueItem(
      10L, "Selam Tesfaye", "UGR/1001/16", "Computer Science", "graduation", "2026",
      "READY_FOR_REGISTRAR", "2026-12-23T12:00:00", null, 4, 4, null, null);

  private static final FinalizeResult FINALIZED = new FinalizeResult(
      10L, "COMPLETED", "2026-12-28T10:15:00", "CP-2026-AB12CD", "2026-12-28T10:15:00");

  @Test
  void listsRequestsWithNormalizedFiltersForRegistrar() {
    FakeStore store = new FakeStore();
    RegistrarService service = new RegistrarService(token -> REGISTRAR, store);

    List<RegistrarQueueItem> items = service.listRequests("reg-token", "  Selam ", "completed");

    assertEquals(List.of(READY_ITEM), items);
    assertEquals("Selam", store.search);
    assertEquals("COMPLETED", store.status);

    service.listRequests("reg-token", null, null);
    assertEquals("", store.search);
    assertEquals("READY_FOR_REGISTRAR", store.status);
  }

  @Test
  void finalizesReadyRequestAndTrimsOptionalNote() {
    FakeStore store = new FakeStore();
    RegistrarService service = new RegistrarService(token -> REGISTRAR, store);
    FinalizeRequestBody body = new FinalizeRequestBody();
    body.setNote("  Verified all clearances.  ");

    FinalizeResult result = service.finalizeRequest("reg-token", "10", body);

    assertEquals(FINALIZED, result);
    assertEquals(10L, store.finalizedRequestId);
    assertEquals(6L, store.registrarId);
    assertEquals("Verified all clearances.", store.note);

    service.finalizeRequest("reg-token", "10", null);
    assertNull(store.note);
  }

  @Test
  void finalizeStillSavesWhenTheCompletionEmailFails() {
    FakeStore store = new FakeStore();
    StudentDecisionMail failingMail = new StudentDecisionMail(
        requestId -> new et.clearpath.dao.StudentMailDao.StudentContact(
            "selam@aau.edu.et", "Selam Tesfaye"),
        (to, subject, text) -> {
          throw new IllegalStateException("SMTP is down.");
        },
        et.clearpath.config.MailSettings.parse(
            "smtp.example.com", "587", null, null, null, "true", "false", "http://localhost:3000"));
    RegistrarService service = new RegistrarService(token -> REGISTRAR, store, failingMail);

    FinalizeResult result = service.finalizeRequest("reg-token", "10", null);

    assertEquals(FINALIZED, result);
    assertEquals(10L, store.finalizedRequestId);
  }

  @Test
  void rejectsUnauthorizedAndNonRegistrarRoles() {
    RegistrarService missingSession = new RegistrarService(token -> null, new FakeStore());
    assertEquals(401, assertThrows(
        ApiException.class, () -> missingSession.listRequests(null, "", null)).getStatus());
    assertEquals(401, assertThrows(
        ApiException.class, () -> missingSession.finalizeRequest(null, "10", null)).getStatus());

    CurrentUser student = new CurrentUser(7L, "Selam", "STUDENT", null, null);
    RegistrarService studentService = new RegistrarService(token -> student, new FakeStore());
    assertEquals(403, assertThrows(
        ApiException.class, () -> studentService.listRequests("tok", "", null)).getStatus());
    assertEquals(403, assertThrows(
        ApiException.class, () -> studentService.finalizeRequest("tok", "10", null)).getStatus());
  }

  @Test
  void validatesFiltersRequestIdAndNoteLength() {
    RegistrarService service = new RegistrarService(token -> REGISTRAR, new FakeStore());

    assertEquals(400, assertThrows(
        ApiException.class, () -> service.listRequests("tok", "", "PENDING")).getStatus());
    assertEquals(400, assertThrows(
        ApiException.class,
        () -> service.listRequests("tok", "x".repeat(RegistrarService.MAX_SEARCH_LENGTH + 1), null))
        .getStatus());
    assertEquals(400, assertThrows(
        ApiException.class, () -> service.finalizeRequest("tok", "abc", null)).getStatus());
    assertEquals(400, assertThrows(
        ApiException.class, () -> service.finalizeRequest("tok", "0", null)).getStatus());

    FinalizeRequestBody longBody = new FinalizeRequestBody();
    longBody.setNote("n".repeat(RegistrarService.MAX_NOTE_LENGTH + 1));
    assertEquals(400, assertThrows(
        ApiException.class, () -> service.finalizeRequest("tok", "10", longBody)).getStatus());
  }

  @Test
  void mapsNotFoundAndConflictFromStore() {
    FakeStore notFoundStore = new FakeStore();
    notFoundStore.finalizeException = new RegistrarDao.RequestNotFoundException();
    RegistrarService notFoundService = new RegistrarService(token -> REGISTRAR, notFoundStore);
    assertEquals(404, assertThrows(
        ApiException.class, () -> notFoundService.finalizeRequest("tok", "99", null)).getStatus());

    FakeStore conflictStore = new FakeStore();
    conflictStore.finalizeException =
        new RegistrarDao.RequestConflictException("This clearance request has already been finalized.");
    RegistrarService conflictService = new RegistrarService(token -> REGISTRAR, conflictStore);
    assertEquals(409, assertThrows(
        ApiException.class, () -> conflictService.finalizeRequest("tok", "10", null)).getStatus());
  }

  private static final class FakeStore implements RegistrarService.RegistrarStore {
    private String search;
    private String status;
    private long finalizedRequestId;
    private long registrarId;
    private String note;
    private SQLException finalizeException;

    @Override
    public List<RegistrarQueueItem> listRequests(String search, String status) {
      this.search = search;
      this.status = status;
      return List.of(READY_ITEM);
    }

    @Override
    public FinalizeResult finalizeRequest(long requestId, long registrarId, String note)
        throws SQLException {
      if (finalizeException != null) {
        throw finalizeException;
      }
      this.finalizedRequestId = requestId;
      this.registrarId = registrarId;
      this.note = note;
      return FINALIZED;
    }
  }
}
