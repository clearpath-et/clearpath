package et.clearpath.util;

import com.google.gson.Gson;
import et.clearpath.model.ApiResponse;
import et.clearpath.model.HealthStatus;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Objects;

/**
 * JSON writer for API responses.
 */
public final class JsonWriter {

  private static final Gson GSON = new Gson();

  private JsonWriter() {
  }

  public static void writeJson(HttpServletResponse response, int status, Object body)
      throws IOException {
    Objects.requireNonNull(body, "body");
    response.setStatus(status);
    response.setCharacterEncoding("UTF-8");
    response.setContentType("application/json");
    PrintWriter out = response.getWriter();
    out.write(GSON.toJson(body));
    out.flush();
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
