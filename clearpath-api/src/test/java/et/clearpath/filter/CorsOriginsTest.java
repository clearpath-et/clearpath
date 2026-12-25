package et.clearpath.filter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CorsOriginsTest {

  @Test
  void nextJsOnPort3000IsAllowed() {
    assertTrue(CorsOrigins.allows("http://localhost:3000"));
    assertTrue(CorsOrigins.allows("http://127.0.0.1:3000"));
    assertTrue(CorsOrigins.allows(" http://localhost:3000 "));
  }

  @Test
  void aDeployedWebOriginCanBeAllowed() {
    assertTrue(CorsOrigins.allows(
        "https://clearpath.example",
        "https://clearpath.example, https://www.clearpath.example"));
    assertFalse(CorsOrigins.allows("https://evil.example", "https://clearpath.example"));
  }

  @Test
  void aDifferentOriginIsRejected() {
    assertFalse(CorsOrigins.allows("http://evil.example"));
    assertFalse(CorsOrigins.allows("http://localhost:8080"));
    assertFalse(CorsOrigins.allows("http://localhost:3001"));
    assertFalse(CorsOrigins.allows("https://localhost:3000"));
    assertFalse(CorsOrigins.allows(null));
    assertFalse(CorsOrigins.allows(""));
  }
}
