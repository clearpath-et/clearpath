package et.clearpath.servlet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import et.clearpath.model.VerifyResult;
import et.clearpath.service.VerifyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerifyServletTest {

  @Test
  void publicCheckReturnsValidNameAndDateWithoutACookie() throws Exception {
    VerifyServlet servlet = new VerifyServlet(new VerifyService() {
      @Override
      public VerifyResult verify(String codeText) {
        assertEquals("CP-2026-AB12CD", codeText);
        return VerifyResult.valid("Selam Tesfaye", "2026-12-30T18:00:00");
      }
    });
    Map<String, Object> sent = new HashMap<>();
    StringWriter body = new StringWriter();

    servlet.doGet(request("/CP-2026-AB12CD"), response(sent, body));

    assertEquals(200, sent.get("status"));
    assertEquals("no-store", sent.get("Cache-Control"));
    JsonObject data = JsonParser.parseString(body.toString()).getAsJsonObject().getAsJsonObject("data");
    assertTrue(data.get("valid").getAsBoolean());
    assertEquals("Selam Tesfaye", data.get("studentName").getAsString());
    assertEquals("2026-12-30T18:00:00", data.get("issuedAt").getAsString());
  }

  @Test
  void fakeCodeReturnsInvalid() throws Exception {
    VerifyServlet servlet = new VerifyServlet(new VerifyService() {
      @Override
      public VerifyResult verify(String codeText) {
        return VerifyResult.invalid();
      }
    });
    Map<String, Object> sent = new HashMap<>();
    StringWriter body = new StringWriter();

    servlet.doGet(request("/CP-2026-ZZZZZZ"), response(sent, body));

    JsonObject data = JsonParser.parseString(body.toString()).getAsJsonObject().getAsJsonObject("data");
    assertFalse(data.get("valid").getAsBoolean());
    assertFalse(data.has("studentName"));
  }

  @Test
  void readsTheCodeFromThePath() {
    assertEquals("CP-2026-AB12CD", VerifyServlet.codeFrom("/CP-2026-AB12CD"));
    assertEquals("", VerifyServlet.codeFrom("/too/many"));
  }

  private static HttpServletRequest request(String pathInfo) {
    return (HttpServletRequest) Proxy.newProxyInstance(
        HttpServletRequest.class.getClassLoader(),
        new Class<?>[] {HttpServletRequest.class},
        (self, method, args) -> "getPathInfo".equals(method.getName()) ? pathInfo : null);
  }

  private static HttpServletResponse response(Map<String, Object> sent, StringWriter body) {
    PrintWriter writer = new PrintWriter(body);
    return (HttpServletResponse) Proxy.newProxyInstance(
        HttpServletResponse.class.getClassLoader(),
        new Class<?>[] {HttpServletResponse.class},
        (self, method, args) -> switch (method.getName()) {
          case "setStatus" -> {
            sent.put("status", args[0]);
            yield null;
          }
          case "setHeader" -> {
            sent.put((String) args[0], args[1]);
            yield null;
          }
          case "getWriter" -> writer;
          default -> null;
        });
  }
}
