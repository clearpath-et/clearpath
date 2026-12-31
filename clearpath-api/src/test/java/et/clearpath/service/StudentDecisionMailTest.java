package et.clearpath.service;

import et.clearpath.config.MailSettings;
import et.clearpath.dao.StudentMailDao;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentDecisionMailTest {

  @Test
  void smtpFailureDoesNotThrowAfterADecision() {
    StudentDecisionMail mail = new StudentDecisionMail(
        requestId -> new StudentMailDao.StudentContact("selam@aau.edu.et", "Selam Tesfaye"),
        (to, subject, body) -> {
          throw new IllegalStateException("SMTP is down.");
        },
        smtpReady());

    mail.sendRejected(12L, "Library", "Unreturned book");
  }

  @Test
  void configuredSmtpSendsTheRejectReason() {
    CapturingMail sender = new CapturingMail();
    StudentDecisionMail mail = new StudentDecisionMail(
        requestId -> new StudentMailDao.StudentContact("selam@aau.edu.et", "Selam Tesfaye"),
        sender,
        smtpReady());

    mail.sendRejected(12L, "Library", "Unreturned book");

    assertEquals(1, sender.bodies.size());
    assertEquals("selam@aau.edu.et", sender.to.get(0));
    assertTrue(sender.bodies.get(0).contains("Unreturned book"));
    assertTrue(sender.subjects.get(0).contains("Library rejected"));
  }

  @Test
  void configuredSmtpSendsTheCompletionCode() {
    CapturingMail sender = new CapturingMail();
    StudentDecisionMail mail = new StudentDecisionMail(
        requestId -> new StudentMailDao.StudentContact("selam@aau.edu.et", "Selam Tesfaye"),
        sender,
        smtpReady());

    mail.sendCompleted(12L, "CP-2026-AB12CD");

    assertEquals(1, sender.bodies.size());
    assertTrue(sender.bodies.get(0).contains("CP-2026-AB12CD"));
  }

  private static MailSettings smtpReady() {
    return MailSettings.parse(
        "smtp.example.com", "587", "mailer", "secret", "noreply@clearpath.local",
        "true", "false", "http://localhost:3000");
  }

  private static final class CapturingMail implements MailSender {
    private final List<String> to = new ArrayList<>();
    private final List<String> subjects = new ArrayList<>();
    private final List<String> bodies = new ArrayList<>();

    @Override
    public void send(String to, String subject, String body) {
      this.to.add(to);
      this.subjects.add(subject);
      this.bodies.add(body);
    }
  }
}
