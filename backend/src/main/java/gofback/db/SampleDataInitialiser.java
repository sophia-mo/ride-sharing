package gofback.db;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.Statement;
import java.sql.SQLException;
import java.nio.charset.StandardCharsets;

public class SampleDataInitialiser {

	public static void initializeSampleData(Connection connection) {
		initializeSampleData(connection, "gof_ride_share");
	}

	public static void initializeSampleData(Connection connection, String schemaName) {
		boolean originalAutoCommit;
		try {
			originalAutoCommit = connection.getAutoCommit();
			connection.setAutoCommit(false);

			// Set search path to the target schema first
			try (Statement setupStmt = connection.createStatement()) {
				setupStmt.execute("SET search_path TO " + quoteIdentifier(schemaName) + ", public");
			}

			InputStream is = SampleDataInitialiser.class.getClassLoader().getResourceAsStream("sample_data.sql");
			if (is == null) {
				throw new RuntimeException("sample_data.sql file not found in resources");
			}

			try (Statement statement = connection.createStatement();
				 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

				System.out.println("Reading sample_data.sql...");
				String line;
				StringBuilder sqlScript = new StringBuilder();

				while ((line = reader.readLine()) != null) {
					sqlScript.append(line).append("\n");
				}

				System.out.println("SQL script length: " + sqlScript.length());

				// Split the script by semicolon to handle multiple statements
				String[] statements = sqlScript.toString().split(";");
				System.out.println("Number of SQL statements: " + statements.length);

				for (String sql : statements) {
					if (!sql.trim().isEmpty()) {
						System.out.println("Executing SQL: " + sql.trim().substring(0, Math.min(50, sql.trim().length())) + "...");
						statement.execute(sql);
					}
				}
				connection.commit();
				System.out.println("Sample data initialized successfully in schema '" + schemaName + "'.");

			} catch (SQLException e) {
				connection.rollback();
				System.err.println("Error executing sample data script: " + e.getMessage());
				throw e;
			} catch (Exception e) {
				connection.rollback();
				System.err.println("Error reading sample data file: " + e.getMessage());
				throw new RuntimeException(e);
			} finally {
				connection.setAutoCommit(originalAutoCommit);
			}

		} catch (SQLException e) {
			System.err.println("Failed during sample data initialization: " + e.getMessage());
		}
	}


	private static String quoteIdentifier(String identifier) {
		// Escape any embedded quotes and wrap with quotes
		return '"' + identifier.replace("\"", "\"\"") + '"';
	}

	public static void main(String[] args) {
		try {
			// Load .env file from parent directory for development
			io.github.cdimascio.dotenv.Dotenv dotenv = io.github.cdimascio.dotenv.Dotenv.configure()
				.directory("../")
				.filename(".env")
				.ignoreIfMissing()
				.load();

			// Set environment variables
			System.setProperty("ENVIRONMENT", "development");
			System.setProperty("DB_URL", dotenv.get("DB_URL"));
			System.setProperty("DB_USERNAME", dotenv.get("DB_USERNAME"));
			System.setProperty("DB_PASSWORD", dotenv.get("DB_PASSWORD"));
			System.setProperty("DB_SCHEMA", dotenv.get("DB_SCHEMA"));
			System.setProperty("DB_SSL", dotenv.get("DB_SSL"));
			System.setProperty("DB_SSLMODE", dotenv.get("DB_SSLMODE"));

			java.sql.Connection connection = gofback.jdbc.Connector.getConnection();
			initializeSampleData(connection);
			connection.close();
			System.out.println("Sample data initialization completed successfully!");
		} catch (Exception e) {
			System.err.println("Failed to initialize sample data: " + e.getMessage());
			e.printStackTrace();
		}
	}
}