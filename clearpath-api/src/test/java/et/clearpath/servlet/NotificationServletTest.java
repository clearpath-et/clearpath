package et.clearpath.servlet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import et.clearpath.model.ApiException;
import et.clearpath.model.Notification;
import et.clearpath.model.NotificationInbox;
import et.clearpath.model.NotificationReadResult;
import et.clearpath.service.NotificationService;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationServletTest {

  @Test
  void listsTheInboxWithoutCaching() throws Exception {
    NotificationServlet servlet = new NotificationServlet(new NotificationService() {
      @Override
      public NotificationInbox list(String token) {
        assertEquals("owner-token", token);
        return new NotificationInbox(
            1,
            List.of(new Notification(
                11L, 4L, "Library rejected your clearance: Unreturned item", false, "2026-12-30T18:00:00")));
      }
    });
    Map<String, Object> sent = new HashMap<>();
    StringWriter body = new StringWriter();

    servlet.doGet(request("owner-token", null), response(sent, body));

    assertEquals(200, sent.get("status"));
    assertEquals("no-store", sent.get("Cache-Control"));
    JsonObject data = JsonParser.parseString(body.toString()).getAsJsonObject().getAsJsonObject("data");
    assertEquals(1, data.get("unreadCount").getAsInt());
    JsonObject item = data.getAsJsonArray("notifications").get(0).getAsJsonObject();
    assertEquals(11, item.get("id").getAsLong());
    assertEquals("Library rejected your clearance: Unreturned item", item.get("message").getAsString());
    assertFalse(item.get("read").getAsBoolean());
  }

  @Test
  void marksOneNotificationRead() throws Exception {
    NotificationServlet servlet = new NotificationServlet(new NotificationService() {
      @Override
      public NotificationReadResult markRead(String token, String idText) {
        assertEquals("owner-token", token);
        assertEquals("11", idText);
        return new NotificationReadResult(
            new Notification(
                11L, 4L, "Library rejected your clearance: Unreturned item", true, "2026-12-30T18:00:00"),
            0);
      }
    });
    Map<String, Object> sent = new HashMap<>();
    StringWriter body = new StringWriter();

    servlet.doPost(request("owner-token", "/11/read"), response(sent, body));

    JsonObject data = JsonParser.parseString(body.toString()).getAsJsonObject().getAsJsonObject("data");
    assertEquals(0, data.get("unreadCount").getAsInt());
    assertTrue(data.getAsJsonObject("notification").get("read").getAsBoolean());
  }

  @Test
  void rejectsAPathThatIsNotAReadAction() {
    assertEquals("11", NotificationServlet.readIdFrom("/11/read"));
    ApiException error = assertThrows(ApiException.class, () -> NotificationServlet.readIdFrom("/11"));
    assertEquals(404, error.getStatus());
  }

  private static HttpServletRequest request(String token, String pathInfo) {
    return (HttpServletRequest) Proxy.newProxyInstance(
        HttpServletRequest.class.getClassLoader(),
        new Class<?>[] {HttpServletRequest.class},
        (self, method, args) -> switch (method.getName()) {
          case "getCookies" -> new Cookie[] {new Cookie(AuthCookie.NAME, token)};
          case "getPathInfo" -> pathInfo;
          default -> null;
        });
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
