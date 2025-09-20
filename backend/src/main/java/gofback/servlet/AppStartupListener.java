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
		System.out.println("AppStartupListener.contextInitialized() called");
		sce.getServletContext().log("AppStartupListener.contextInitialized() called");

		// Skip database initialization for testing
		System.out.println("Skipping database initialization for testing");
		return;

		/*
		try (Connection connection = Connector.getConnection()) {
			String schema = Connector.getConfiguredSchema();
			System.out.println("Initializing schema: " + schema);
			SchemaInitialiser.initializeSchema(connection, schema);
			sce.getServletContext().log("Database schema check/initialisation completed for schema '" + schema + "'.");

			// Initialize sample data in development environment (and temporarily in production for testing)
			String environment = Connector.getCurrentEnvironment();
			System.out.println("Current environment: " + environment);
			if ("development".equals(environment) || "production".equals(environment)) {
				System.out.println("Initializing sample data for environment: " + environment);
				SampleDataInitialiser.initializeSampleData(connection, schema);
				sce.getServletContext().log("Sample data initialization completed for schema '" + schema + "'.");
			} else {
				System.out.println("Skipping sample data initialization for environment: " + environment);
			}
		} catch (SQLException e) {
			System.err.println("Failed to initialise database: " + e.getMessage());
			e.printStackTrace();
			sce.getServletContext().log("Failed to initialise database: " + e.getMessage(), e);
		}
		*/
	}

	@Override
	public void contextDestroyed(ServletContextEvent sce) {
		// No-op
	}
}
