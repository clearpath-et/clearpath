package et.clearpath.service;

import et.clearpath.config.MailSettings;
import et.clearpath.dao.StudentMailDao;

/**
 * Emails the student after a rejection or a finished clearance.
 * A failed send is logged and never undoes the saved decision.
 */
public class StudentDecisionMail {

  private final ContactLookup contacts;
  private final MailSender mailSender;
  private final MailSettings mailSettings;

  public StudentDecisionMail() {
    MailSettings settings = MailSettings.fromEnvironment();
    this.contacts = new DaoLookup(new StudentMailDao());
    this.mailSender = new SmtpMailSender(settings);
    this.mailSettings = settings;
  }

  StudentDecisionMail(ContactLookup contacts, MailSender mailSender, MailSettings mailSettings) {
    this.contacts = contacts;
    this.mailSender = mailSender;
    this.mailSettings = mailSettings;
  }

  static StudentDecisionMail noop() {
    return new StudentDecisionMail(
        requestId -> null,
        (to, subject, body) -> {
        },
        MailSettings.withoutSmtp());
  }

  public void sendRejected(long requestId, String officeName, String reason) {
    String office = officeName == null || officeName.isBlank() ? "An office" : officeName.trim();
    String detail = reason == null ? "" : reason.trim();
    send(
        requestId,
        office + " rejected your clearance",
        contact -> "Hello " + name(contact) + ",\n\n"
            + office + " rejected your clearance request.\n\n"
            + "Reason:\n"
            + (detail.isEmpty() ? "No reason was written." : detail)
            + "\n\nOpen ClearPath to read the note and ask for a re-check:\n"
            + mailSettings.webOrigin() + "/student\n");
  }

  public void sendCompleted(long requestId, String verificationCode) {
    String code = verificationCode == null ? "" : verificationCode.trim();
    send(
        requestId,
        "Your clearance is complete",
        contact -> "Hello " + name(contact) + ",\n\n"
            + "Your clearance is complete."
            + (code.isEmpty() ? "" : " Verification code: " + code + ".")
            + "\n\nCheck the certificate here:\n"
            + mailSettings.webOrigin() + (code.isEmpty() ? "/verify" : "/verify/" + code)
            + "\n");
  }

  private void send(long requestId, String subject, BodyWriter bodyWriter) {
    try {
      StudentMailDao.StudentContact contact = contacts.findByRequestId(requestId);
      if (contact == null || contact.email() == null || contact.email().isBlank()) {
        System.err.println("Decision email was not sent: the student email was missing.");
        return;
      }
      String body = bodyWriter.write(contact);
      if (mailSettings.debug()) {
        System.err.println("Decision email (MAIL_DEBUG) to " + contact.email() + ": " + subject);
      }
      if (!mailSettings.smtpReady()) {
        System.err.println("Decision email was not sent: SMTP is not configured.");
        return;
      }
      mailSender.send(contact.email(), subject, body);
    } catch (Exception exception) {
      System.err.println("Decision email was not sent: " + exception.getMessage());
    }
  }

  private static String name(StudentMailDao.StudentContact contact) {
    if (contact.fullName() == null || contact.fullName().isBlank()) {
      return "student";
    }
    return contact.fullName().trim();
  }

  @FunctionalInterface
  interface ContactLookup {
    StudentMailDao.StudentContact findByRequestId(long requestId) throws Exception;
  }

  @FunctionalInterface
  private interface BodyWriter {
    String write(StudentMailDao.StudentContact contact);
  }

  private record DaoLookup(StudentMailDao dao) implements ContactLookup {
    @Override
    public StudentMailDao.StudentContact findByRequestId(long requestId) throws Exception {
      return dao.findByRequestId(requestId);
    }
  }
}
