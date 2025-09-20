package gofback.servlet;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AppStartupListener implements ServletContextListener {
	@Override
	public void contextInitialized(ServletContextEvent sce) {
		System.out.println("AppStartupListener.contextInitialized() called");
		sce.getServletContext().log("AppStartupListener.contextInitialized() called");

		// Application startup completed - no database initialization needed for production
		System.out.println("Application startup completed");
	}

	@Override
	public void contextDestroyed(ServletContextEvent sce) {
		// No-op
	}
}
