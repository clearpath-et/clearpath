package et.clearpath.config;

import et.clearpath.util.JwtUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Starts the pool with the API and fails startup when MySQL or the JWT secret is missing.
 */
@WebListener
public class DbStartupListener implements ServletContextListener {

  @Override
  public void contextInitialized(ServletContextEvent event) {
    JwtUtil.requireSecret();
    DbConfig.start();
  }

  @Override
  public void contextDestroyed(ServletContextEvent event) {
    DbConfig.stop();
  }
}
