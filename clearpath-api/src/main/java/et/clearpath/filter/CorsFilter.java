package et.clearpath.filter;

import et.clearpath.util.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Lets the Next.js site call the API with cookies. Other browser origins are rejected.
 */
public class CorsFilter implements Filter {

  static final String REJECTED = "This origin cannot call the API.";
  static final String ALLOW_METHODS = "GET, POST, PUT, PATCH, DELETE, OPTIONS";
  static final String ALLOW_HEADERS = "Accept, Content-Type, Authorization";

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    HttpServletRequest httpRequest = (HttpServletRequest) request;
    HttpServletResponse httpResponse = (HttpServletResponse) response;
    String origin = httpRequest.getHeader("Origin");

    if (origin != null && !origin.isBlank()) {
      if (!CorsOrigins.allows(origin)) {
        if (!httpResponse.isCommitted()) {
          JsonUtil.writeError(httpResponse, HttpServletResponse.SC_FORBIDDEN, REJECTED);
        }
        return;
      }
      addCorsHeaders(httpResponse, origin.trim());
    }

    if ("OPTIONS".equalsIgnoreCase(httpRequest.getMethod())) {
      httpResponse.setStatus(HttpServletResponse.SC_OK);
      return;
    }

    chain.doFilter(request, response);
  }

  private static void addCorsHeaders(HttpServletResponse response, String origin) {
    response.setHeader("Access-Control-Allow-Origin", origin);
    response.setHeader("Access-Control-Allow-Credentials", "true");
    response.setHeader("Access-Control-Allow-Methods", ALLOW_METHODS);
    response.setHeader("Access-Control-Allow-Headers", ALLOW_HEADERS);
    response.setHeader("Vary", "Origin");
  }
}
