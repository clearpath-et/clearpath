package et.clearpath.filter;

import et.clearpath.model.ApiException;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Turns API exceptions into {@code { "success": false, "error": "..." }}.
 */
@WebFilter(filterName = "ApiErrorFilter", urlPatterns = "/api/*")
public class ApiErrorFilter implements Filter {

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    HttpServletResponse httpResponse = (HttpServletResponse) response;
    try {
      chain.doFilter(request, response);
    } catch (ApiException exception) {
      if (!httpResponse.isCommitted()) {
        JsonUtil.writeError(httpResponse, exception.getStatus(), exception.getMessage());
      }
    } catch (ServletException exception) {
      Throwable cause = exception.getCause();
      if (cause instanceof ApiException apiException) {
        if (!httpResponse.isCommitted()) {
          JsonUtil.writeError(httpResponse, apiException.getStatus(), apiException.getMessage());
        }
        return;
      }
      if (!httpResponse.isCommitted()) {
        JsonUtil.writeError(
            httpResponse,
            HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
            "Something went wrong. Try again.");
      }
    } catch (RuntimeException exception) {
      if (!httpResponse.isCommitted()) {
        JsonUtil.writeError(
            httpResponse,
            HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
            "Something went wrong. Try again.");
      }
    }
  }
}
