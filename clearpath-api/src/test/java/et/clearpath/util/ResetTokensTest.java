package et.clearpath.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ResetTokensTest {

  @Test
  void hashIsStableAndDoesNotEqualTheRawToken() {
    String token = ResetTokens.create();
    String hash = ResetTokens.hash(token);

    assertEquals(64, token.length());
    assertEquals(64, hash.length());
    assertEquals(hash, ResetTokens.hash(token));
    assertNotEquals(token, hash);
  }

  @Test
  void blankTokenCannotBeHashed() {
    assertThrows(IllegalArgumentException.class, () -> ResetTokens.hash(" "));
  }
}
