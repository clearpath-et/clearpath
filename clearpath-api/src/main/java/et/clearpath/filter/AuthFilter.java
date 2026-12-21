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
 * Rejects private API calls before a servlet runs. Public verify stays open.
 */
@WebFilter(filterName = "AuthFilter", urlPatterns = {"/api/*", "/verify/*"})
public class AuthFilter implements Filter {

  public static final String USER_ID = "userId";
  public static final String ROLE = "role";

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

    try {
      JwtUtil.Session session = JwtUtil.requireSession(AuthCookie.read(httpRequest));
      httpRequest.setAttribute(USER_ID, session.userId());
      httpRequest.setAttribute(ROLE, session.role());
      chain.doFilter(request, response);
    } catch (ApiException exception) {
      if (!httpResponse.isCommitted()) {
        JsonUtil.writeError(httpResponse, exception.getStatus(), exception.getMessage());
      }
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
