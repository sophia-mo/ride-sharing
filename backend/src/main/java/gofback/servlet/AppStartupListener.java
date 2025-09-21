package gofback.servlet;

import gofback.db.SchemaInitialiser;
import gofback.jdbc.Connector;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AppStartupListener implements ServletContextListener {
	@Override
	public void contextInitialized(ServletContextEvent sce) {
		System.out.println("AppStartupListener.contextInitialized() called");
		sce.getServletContext().log("AppStartupListener.contextInitialized() called");

		// Initialize database schema
		try {
			System.out.println("Initializing database schema...");
			java.sql.Connection connection = Connector.getConnection();
			SchemaInitialiser.initializeSchema(connection);
			connection.close();
			System.out.println("Database schema initialization completed");
		} catch (Exception e) {
			System.err.println("Failed to initialize database schema: " + e.getMessage());
			e.printStackTrace();
		}

		System.out.println("Application startup completed");
	}

	@Override
	public void contextDestroyed(ServletContextEvent sce) {
		// No-op
	}
}
