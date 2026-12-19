package et.clearpath.config;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Starts the pool with the API and fails startup when MySQL cannot be reached.
 */
@WebListener
public class DbStartupListener implements ServletContextListener {

  @Override
  public void contextInitialized(ServletContextEvent event) {
    DbConfig.start();
  }

  @Override
  public void contextDestroyed(ServletContextEvent event) {
    DbConfig.stop();
  }
}
