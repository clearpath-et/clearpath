package et.clearpath.util;

import et.clearpath.model.ApiResponse;
import et.clearpath.model.HealthStatus;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Objects;

/**
 * Minimal JSON writer for Day 1 responses (no external JSON library yet).
 */
public final class JsonWriter {

  private JsonWriter() {
  }

  public static void write(HttpServletResponse response, ApiResponse<HealthStatus> body)
      throws IOException {
    Objects.requireNonNull(body, "body");
    HealthStatus data = Objects.requireNonNull(body.getData(), "data");

    response.setStatus(HttpServletResponse.SC_OK);
    response.setCharacterEncoding("UTF-8");
    response.setContentType("application/json");

    String json = "{\"success\":" + body.isSuccess()
        + ",\"data\":{\"status\":\"" + escape(data.getStatus()) + "\"}}";

    PrintWriter out = response.getWriter();
    out.write(json);
    out.flush();
  }

  private static String escape(String value) {
    if (value == null) {
      return "";
    }
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
  }
}
