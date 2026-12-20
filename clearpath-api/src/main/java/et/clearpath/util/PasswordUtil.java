package et.clearpath.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Hashes passwords with BCrypt. Never log or return the plain password.
 */
public final class PasswordUtil {

  public static final int MIN_LENGTH = 8;

  private PasswordUtil() {
  }

  public static String hash(String password) {
    requireLength(password);
    return BCrypt.hashpw(password, BCrypt.gensalt());
  }

  public static boolean matches(String password, String hash) {
    if (password == null || hash == null || hash.isBlank()) {
      return false;
    }
    try {
      return BCrypt.checkpw(password, hash);
    } catch (IllegalArgumentException exception) {
      return false;
    }
  }

  public static void requireLength(String password) {
    if (password == null || password.length() < MIN_LENGTH) {
      throw new IllegalArgumentException("Password must be at least 8 characters.");
    }
  }
}
