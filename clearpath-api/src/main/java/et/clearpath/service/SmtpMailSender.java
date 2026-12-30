package et.clearpath.service;

import et.clearpath.config.MailSettings;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

/**
 * Sends mail through the SMTP host in the environment.
 */
public final class SmtpMailSender implements MailSender {

  private final MailSettings settings;

  public SmtpMailSender(MailSettings settings) {
    this.settings = settings;
  }

  @Override
  public void send(String to, String subject, String body) {
    if (!settings.smtpReady()) {
      throw new IllegalStateException("SMTP is not configured.");
    }
    try {
      Session session = Session.getInstance(properties(), authenticator());
      MimeMessage message = new MimeMessage(session);
      message.setFrom(new InternetAddress(settings.from()));
      message.setRecipient(Message.RecipientType.TO, new InternetAddress(to));
      message.setSubject(subject, "UTF-8");
      message.setText(body, "UTF-8");
      Transport.send(message);
    } catch (MessagingException exception) {
      throw new IllegalStateException("The reset email could not be sent.", exception);
    }
  }

  private Properties properties() {
    Properties properties = new Properties();
    properties.put("mail.smtp.host", settings.host());
    properties.put("mail.smtp.port", String.valueOf(settings.port()));
    properties.put("mail.smtp.auth", settings.user() == null ? "false" : "true");
    properties.put("mail.smtp.starttls.enable", settings.startTls() ? "true" : "false");
    return properties;
  }

  private Authenticator authenticator() {
    if (settings.user() == null) {
      return null;
    }
    return new Authenticator() {
      @Override
      protected PasswordAuthentication getPasswordAuthentication() {
        return new PasswordAuthentication(
            settings.user(), settings.password() == null ? "" : settings.password());
      }
    };
  }
}
