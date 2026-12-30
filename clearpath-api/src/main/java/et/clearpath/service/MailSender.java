package et.clearpath.service;

/**
 * Sends one email. Password reset uses this after a hashed token is stored.
 */
public interface MailSender {

  void send(String to, String subject, String body);
}
