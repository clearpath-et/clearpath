package et.clearpath.servlet;

import et.clearpath.model.ApiException;
import et.clearpath.model.StepDecisionRequest;
import et.clearpath.service.OfficeStepService;
import et.clearpath.service.StepRecheckService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code POST /api/steps/{id}/approve}, {@code reject}, and {@code recheck}.
 */
@WebServlet(name = "StepDecisionServlet", urlPatterns = "/api/steps/*")
public class StepDecisionServlet extends HttpServlet {

  private final OfficeStepService stepService = new OfficeStepService();
  private final StepRecheckService recheckService = new StepRecheckService();

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String extra = request.getPathInfo();
    String[] parts = split(extra);
    if (parts.length != 2) {
      throw notFound();
    }

    String idText = parts[0];
    String action = parts[1];
    String token = AuthCookie.read(request);

    if ("recheck".equals(action)) {
      JsonUtil.writeOk(response, recheckService.requestRecheck(token, idText));
      return;
    }

    StepDecisionRequest body = JsonUtil.readOptional(request, StepDecisionRequest.class);
    if ("approve".equals(action)) {
      JsonUtil.writeOk(response, stepService.approve(token, idText, body));
      return;
    }
    if ("reject".equals(action)) {
      JsonUtil.writeOk(response, stepService.reject(token, idText, body));
      return;
    }
    throw notFound();
  }

  private static String[] split(String extra) {
    if (extra == null || extra.isBlank()) {
      return new String[0];
    }
    String clean = extra.startsWith("/") ? extra.substring(1) : extra;
    if (clean.endsWith("/")) {
      clean = clean.substring(0, clean.length() - 1);
    }
    if (clean.isBlank()) {
      return new String[0];
    }
    return clean.split("/");
  }

  private static ApiException notFound() {
    return new ApiException(
        HttpServletResponse.SC_NOT_FOUND, "That clearance step action was not found.");
  }
}
