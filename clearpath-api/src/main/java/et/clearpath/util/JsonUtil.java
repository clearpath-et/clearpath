package et.clearpath.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import et.clearpath.model.ApiException;
import et.clearpath.model.ApiResponse;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.OfficeStepItem;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

/**
 * Reads and writes the shared API JSON shape.
 */
public final class JsonUtil {

  private static final Gson GSON = new GsonBuilder()
      .registerTypeAdapter(ClearanceStep.class, new ClearanceStepAdapter())
      .registerTypeAdapter(OfficeStepItem.class, new OfficeStepItemAdapter())
      .create();

  private JsonUtil() {
  }

  public static <T> T read(HttpServletRequest request, Class<T> type) {
    try {
      String body = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
      if (body.isBlank()) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Send the form as JSON.");
      }
      return parse(body, type);
    } catch (IOException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Could not read the request.");
    }
  }

  public static <T> T readOptional(HttpServletRequest request, Class<T> type) {
    try {
      String body = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
      if (body.isBlank()) {
        return null;
      }
      return parse(body, type);
    } catch (IOException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Could not read the request.");
    }
  }

  private static <T> T parse(String body, Class<T> type) {
    try {
      T value = GSON.fromJson(body, type);
      if (value == null) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Send the form as JSON.");
      }
      return value;
    } catch (JsonSyntaxException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Send the form as JSON.");
    }
  }

  public static void writeOk(HttpServletResponse response, Object data) throws IOException {
    write(response, HttpServletResponse.SC_OK, ApiResponse.ok(data));
  }

  public static void writeError(HttpServletResponse response, int status, String message)
      throws IOException {
    write(response, status, ApiResponse.fail(message));
  }

  public static void write(HttpServletResponse response, int status, Object body)
      throws IOException {
    response.setStatus(status);
    response.setCharacterEncoding("UTF-8");
    response.setContentType("application/json");
    PrintWriter out = response.getWriter();
    out.write(GSON.toJson(body));
    out.flush();
  }

  public static String toJson(Object body) {
    return GSON.toJson(body);
  }
}
