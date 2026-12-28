package et.clearpath.servlet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import et.clearpath.model.ApiException;
import et.clearpath.model.OfficePending;
import et.clearpath.model.ReportSummary;
import et.clearpath.service.ReportService;
import et.clearpath.util.AuthCookie;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportsServletTest {

  @Test
  void writesTheSummaryFromTheLoginCookieWithoutCaching() throws Exception {
    String[] seenToken = new String[1];
    ReportsServlet servlet = new ReportsServlet(new ReportService() {
      @Override
      public ReportSummary summary(String token) {
        seenToken[0] = token;
        return new ReportSummary(4, 2, 1, 1, List.of(new OfficePending(5L, "Registrar", 1)));
      }
    });
    Map<String, Object> sent = new HashMap<>();
    StringWriter body = new StringWriter();

    servlet.doGet(request("admin-token"), response(sent, body));

    assertEquals("admin-token", seenToken[0]);
    assertEquals(200, sent.get("status"));
    assertEquals("no-store", sent.get("Cache-Control"));
    JsonObject json = JsonParser.parseString(body.toString()).getAsJsonObject();
    assertTrue(json.get("success").getAsBoolean());
    JsonObject data = json.getAsJsonObject("data");
    assertEquals(4, data.get("total").getAsInt());
    assertEquals(2, data.get("pending").getAsInt());
    assertEquals(1, data.get("rejected").getAsInt());
    assertEquals(1, data.get("completed").getAsInt());
    JsonObject office = data.getAsJsonArray("offices").get(0).getAsJsonObject();
    assertEquals(5, office.get("id").getAsLong());
    assertEquals("Registrar", office.get("name").getAsString());
    assertEquals(1, office.get("pending").getAsInt());
  }

  @Test
  void passesForbiddenErrorsToTheErrorFilter() {
    ReportsServlet servlet = new ReportsServlet(new ReportService() {
      @Override
      public ReportSummary summary(String token) {
        throw new ApiException(403, "Forbidden");
      }
    });
    StringWriter body = new StringWriter();

    ApiException error = assertThrows(ApiException.class,
        () -> servlet.doGet(request("student-token"), response(new HashMap<>(), body)));

    assertEquals(403, error.getStatus());
    assertEquals("", body.toString());
  }

  private static HttpServletRequest request(String token) {
    return (HttpServletRequest) Proxy.newProxyInstance(
        HttpServletRequest.class.getClassLoader(),
        new Class<?>[] {HttpServletRequest.class},
        (self, method, args) -> "getCookies".equals(method.getName())
            ? new Cookie[] {new Cookie(AuthCookie.NAME, token)}
            : null);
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
