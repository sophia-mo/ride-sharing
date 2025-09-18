package gofback.servlet;

import gofback.db.SchemaInitialiser;
import gofback.db.SampleDataInitialiser;
import gofback.jdbc.Connector;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.sql.Connection;
import java.sql.SQLException;

@WebListener
public class AppStartupListener implements ServletContextListener {
	@Override
	public void contextInitialized(ServletContextEvent sce) {
		try (Connection connection = Connector.getConnection()) {
			String schema = Connector.getConfiguredSchema();
			SchemaInitialiser.initializeSchema(connection, schema);
			sce.getServletContext().log("Database schema check/initialisation completed for schema '" + schema + "'.");

			// Initialize sample data in development environment (and temporarily in production for testing)
			String environment = Connector.getCurrentEnvironment();
			if ("development".equals(environment) || "production".equals(environment)) {
				SampleDataInitialiser.initializeSampleData(connection, schema);
				sce.getServletContext().log("Sample data initialization completed for schema '" + schema + "'.");
			}
		} catch (SQLException e) {
			sce.getServletContext().log("Failed to initialise database: " + e.getMessage(), e);
		}
	}

	@Override
	public void contextDestroyed(ServletContextEvent sce) {
		// No-op
	}
}
