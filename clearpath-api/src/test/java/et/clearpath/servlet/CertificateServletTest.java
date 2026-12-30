package et.clearpath.servlet;

import et.clearpath.model.ApiException;
import et.clearpath.model.CertificateDownload;
import et.clearpath.service.CertificateService;
import et.clearpath.util.AuthCookie;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CertificateServletTest {

  @Test
  void writesThePdfAsADownload() throws Exception {
    byte[] pdf = "%PDF-1.4 certificate".getBytes(StandardCharsets.US_ASCII);
    CertificateServlet servlet = new CertificateServlet(new CertificateService() {
      @Override
      public CertificateDownload download(String token, String idText) {
        assertEquals("owner-token", token);
        assertEquals("12", idText);
        return new CertificateDownload("CP-2026-AB12CD.pdf", pdf);
      }
    });
    Map<String, Object> sent = new HashMap<>();
    ByteArrayOutputStream body = new ByteArrayOutputStream();

    servlet.doGet(request("owner-token", "/12/pdf"), response(sent, body));

    assertEquals(200, sent.get("status"));
    assertEquals("application/pdf", sent.get("contentType"));
    assertEquals("no-store", sent.get("Cache-Control"));
    assertEquals("attachment; filename=\"CP-2026-AB12CD.pdf\"", sent.get("Content-Disposition"));
    assertArrayEquals(pdf, body.toByteArray());
  }

  @Test
  void rejectsAPathThatIsNotAPdfDownload() {
    assertEquals("12", CertificateServlet.requestIdFrom("/12/pdf"));
    ApiException error = assertThrows(ApiException.class, () -> CertificateServlet.requestIdFrom("/12"));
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

  private static HttpServletResponse response(Map<String, Object> sent, ByteArrayOutputStream body) {
    ServletOutputStream out = new ServletOutputStream() {
      @Override
      public void write(int value) {
        body.write(value);
      }

      @Override
      public boolean isReady() {
        return true;
      }

      @Override
      public void setWriteListener(WriteListener listener) {
      }
    };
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
          case "setContentType" -> {
            sent.put("contentType", args[0]);
            yield null;
          }
          case "setContentLength" -> {
            sent.put("contentLength", args[0]);
            yield null;
          }
          case "getOutputStream" -> out;
          default -> null;
        });
  }
}
