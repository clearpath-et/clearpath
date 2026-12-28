package et.clearpath.servlet;

import et.clearpath.dao.ClearanceRequestDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ClearanceRequestDetail;
import et.clearpath.util.AuthUtil;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code GET /api/requests/{id}} — returns clearance request status, steps, and certificate
 * summary for the owning student or authorized staff.
 */
@WebServlet(name = "RequestServlet", urlPatterns = "/api/requests/*")
public class RequestServlet extends HttpServlet {

  private static final Pattern REQUEST_PATH = Pattern.compile("^/(\\d+)$");
  private static final Set<String> STAFF_ROLES = Set.of(
      "REGISTRAR",
      "ADMIN",
      "OFFICE_STAFF",
      "DEPARTMENT_HEAD");

  private final ClearanceRequestDao requestDao = new ClearanceRequestDao();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String pathInfo = request.getPathInfo();
    if (pathInfo == null) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "Request not found.");
    }
    Matcher matcher = REQUEST_PATH.matcher(pathInfo);
    if (!matcher.matches()) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "Request not found.");
    }

    long requestId;
    try {
      requestId = Long.parseLong(matcher.group(1));
    } catch (NumberFormatException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Invalid request ID.");
    }
    if (requestId < 1) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Invalid request ID.");
    }

    AuthUtil.AuthUser actor = AuthUtil.requireUser(request);

    ClearanceRequestDetail detail;
    try {
      detail = requestDao.findDetailById(requestId);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not load the clearance request.");
    }

    if (detail == null) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "Request not found.");
    }

    boolean isOwner = actor.id() == detail.getStudentId();
    boolean isStaff = STAFF_ROLES.contains(actor.role());
    if (!isOwner && !isStaff) {
      throw new ApiException(
          HttpServletResponse.SC_FORBIDDEN,
          "You do not have permission to view this clearance request.");
    }

    JsonUtil.writeOk(response, detail);
  }
}
