package et.clearpath.servlet;

import et.clearpath.dao.UserDao;
import et.clearpath.model.AdminUserItem;
import et.clearpath.model.ApiException;
import et.clearpath.model.ApiResponse;
import et.clearpath.model.CreateUserRequest;
import et.clearpath.model.UpdateUserStatusRequest;
import et.clearpath.service.AdminUserService;
import et.clearpath.util.AuthUtil;
import et.clearpath.util.JsonUtil;
import et.clearpath.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Admin user management:
 * <ul>
 *   <li>{@code GET /api/admin/users} — list users</li>
 *   <li>{@code POST /api/admin/users} — create a staff or student account</li>
 *   <li>{@code PATCH /api/admin/users/{id}} — enable or disable an account</li>
 * </ul>
 */
@WebServlet(
    name = "AdminUsersServlet",
    urlPatterns = {"/api/admin/users", "/api/admin/users/*"})
public class AdminUsersServlet extends HttpServlet {

  private static final Pattern USER_ID_PATH = Pattern.compile("^/(\\d+)$");

  private final UserDao userDao = new UserDao();
  private final AdminUserService adminUserService = new AdminUserService();

  @Override
  protected void service(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    if ("PATCH".equalsIgnoreCase(request.getMethod())) {
      doPatch(request, response);
      return;
    }
    super.service(request, response);
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String pathInfo = request.getPathInfo();
    if (pathInfo != null && !pathInfo.isBlank() && !"/".equals(pathInfo)) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "User endpoint not found.");
    }

    AuthUtil.AuthUser actor = AuthUtil.requireUser(request);
    adminUserService.requireAdmin(actor);

    try {
      List<AdminUserItem> users = userDao.listAllUsers();
      JsonUtil.writeOk(response, users);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not load users.");
    }
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    AuthUtil.AuthUser actor = AuthUtil.requireUser(request);
    adminUserService.requireAdmin(actor);

    CreateUserRequest body = JsonUtil.read(request, CreateUserRequest.class);
    AdminUserService.ValidatedCreateUser validated = adminUserService.validateCreate(body);

    try {
      if (validated.officeId() != null && !userDao.officeExists(validated.officeId())) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Select an office that exists.");
      }
      if (validated.departmentId() != null
          && !userDao.departmentExists(validated.departmentId())) {
        throw new ApiException(
            HttpServletResponse.SC_BAD_REQUEST,
            "Select a department that exists.");
      }
      if (userDao.universityIdTaken(validated.universityId())) {
        throw new ApiException(
            HttpServletResponse.SC_BAD_REQUEST,
            "University ID is already registered.");
      }
      if (userDao.emailTaken(validated.email())) {
        throw new ApiException(
            HttpServletResponse.SC_BAD_REQUEST,
            "Email is already registered.");
      }

      String hash = PasswordUtil.hash(validated.password());
      AdminUserItem created = userDao.insertUser(
          validated.universityId(),
          validated.fullName(),
          validated.email(),
          validated.phone(),
          hash,
          validated.role(),
          validated.departmentId(),
          validated.officeId());
      JsonUtil.write(response, HttpServletResponse.SC_CREATED, ApiResponse.ok(created));
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not create the user. Try again.");
    }
  }

  protected void doPatch(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    long userId = parseUserId(request.getPathInfo());
    AuthUtil.AuthUser actor = AuthUtil.requireUser(request);
    adminUserService.requireAdmin(actor);

    UpdateUserStatusRequest body = JsonUtil.read(request, UpdateUserStatusRequest.class);
    boolean active = adminUserService.validateStatusUpdate(userId, actor, body);

    try {
      AdminUserItem updated = userDao.updateActive(userId, active);
      if (updated == null) {
        throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "User not found.");
      }
      JsonUtil.writeOk(response, updated);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not update the user status.");
    }
  }

  private static long parseUserId(String pathInfo) {
    if (pathInfo == null) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "User not found.");
    }
    Matcher matcher = USER_ID_PATH.matcher(pathInfo);
    if (!matcher.matches()) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "User not found.");
    }
    try {
      long userId = Long.parseLong(matcher.group(1));
      if (userId < 1) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Invalid user ID.");
      }
      return userId;
    } catch (NumberFormatException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Invalid user ID.");
    }
  }
}
