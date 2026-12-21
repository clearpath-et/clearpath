package et.clearpath.filter;

import et.clearpath.model.ApiException;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import et.clearpath.util.JwtUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Blocks a signed-in user from another role's API. Office ownership is checked later.
 */
@WebFilter(filterName = "RoleFilter", urlPatterns = "/api/*")
public class RoleFilter implements Filter {

  static final String FORBIDDEN = "You do not have access to this API.";

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    HttpServletRequest httpRequest = (HttpServletRequest) request;
    HttpServletResponse httpResponse = (HttpServletResponse) response;
    String path = path(httpRequest);

    if (AuthPaths.isPublic(httpRequest.getMethod(), path)) {
      chain.doFilter(request, response);
      return;
    }

    String role = roleOn(httpRequest);
    if (role == null) {
      if (!httpResponse.isCommitted()) {
        JsonUtil.writeError(
            httpResponse,
            HttpServletResponse.SC_UNAUTHORIZED,
            "Sign in to continue.");
      }
      return;
    }

    if (!RolePaths.allows(role, httpRequest.getMethod(), path)) {
      if (!httpResponse.isCommitted()) {
        JsonUtil.writeError(httpResponse, HttpServletResponse.SC_FORBIDDEN, FORBIDDEN);
      }
      return;
    }

    chain.doFilter(request, response);
  }

  private static String roleOn(HttpServletRequest request) {
    Object attribute = request.getAttribute(AuthFilter.ROLE);
    if (attribute instanceof String role && !role.isBlank()) {
      return role;
    }
    try {
      JwtUtil.Session session = JwtUtil.requireSession(AuthCookie.read(request));
      request.setAttribute(AuthFilter.USER_ID, session.userId());
      request.setAttribute(AuthFilter.ROLE, session.role());
      return session.role();
    } catch (ApiException exception) {
      return null;
    }
  }

  private static String path(HttpServletRequest request) {
    String uri = request.getRequestURI();
    String context = request.getContextPath();
    if (context != null && !context.isEmpty() && uri.startsWith(context)) {
      return uri.substring(context.length());
    }
    return uri;
  }
}
