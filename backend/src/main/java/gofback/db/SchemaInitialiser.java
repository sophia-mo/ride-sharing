package gofback.db;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.Statement;
import java.sql.SQLException;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class SchemaInitialiser {

	public static void initializeSchema(Connection connection) {
		// Default to the requested schema name when not provided explicitly
		initializeSchema(connection, "gof_ride_share");
	}

	public static void initializeSchema(Connection connection, String schemaName) {
		boolean originalAutoCommit;
		try {
			originalAutoCommit = connection.getAutoCommit();
			connection.setAutoCommit(false);

			if (schemaExists(connection, schemaName) && tablesExist(connection, schemaName)) {
				System.out.println("Schema '" + schemaName + "' and tables already exist. Skipping initialisation.");
				connection.commit();
				return;
			}

			// Create schema and set search path for subsequent DDL execution
			try (Statement setupStmt = connection.createStatement()) {
				setupStmt.execute("CREATE SCHEMA IF NOT EXISTS " + quoteIdentifier(schemaName));
				setupStmt.execute("SET search_path TO " + quoteIdentifier(schemaName));
			}

			try (Statement statement = connection.createStatement();
				 InputStream is = SchemaInitialiser.class.getClassLoader().getResourceAsStream("schema.sql");
				 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

				String line;
				StringBuilder sqlScript = new StringBuilder();

				while ((line = reader.readLine()) != null) {
					sqlScript.append(line).append("\n");
				}

				// Split the script by semicolon to handle multiple statements
				String[] statements = sqlScript.toString().split(";");

				for (String sql : statements) {
					if (sql.trim().length() > 0) {
						statement.execute(sql);
					}
				}
				connection.commit();
				System.out.println("Database schema initialised successfully in schema '" + schemaName + "'.");

			} catch (SQLException e) {
				connection.rollback();
				System.err.println("Error executing SQL script: " + e.getMessage());
				throw e;
			} catch (Exception e) {
				connection.rollback();
				System.err.println("Error reading schema file: " + e.getMessage());
				throw new RuntimeException(e);
			} finally {
				connection.setAutoCommit(originalAutoCommit);
			}

		} catch (SQLException e) {
			System.err.println("Failed during schema initialisation: " + e.getMessage());
		}
	}

	private static boolean schemaExists(Connection connection, String schemaName) {
		String sql = "SELECT schema_name FROM information_schema.schemata WHERE schema_name = ?";
		try (PreparedStatement ps = connection.prepareStatement(sql)) {
			ps.setString(1, schemaName);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		} catch (SQLException e) {
			System.err.println("Error checking schema existence: " + e.getMessage());
			return false; // If check fails, fall back to initialising
		}
	}

	private static boolean tablesExist(Connection connection, String schemaName) {
		String sql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ? AND table_name = 'app_user'";
		try (PreparedStatement ps = connection.prepareStatement(sql)) {
			ps.setString(1, schemaName);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					return rs.getInt(1) > 0;
				}
			}
		} catch (SQLException e) {
			System.err.println("Error checking table existence: " + e.getMessage());
			return false; // If check fails, fall back to initialising
		}
		return false;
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

			System.out.println("Loaded DB_URL: " + dotenv.get("DB_URL"));

			java.sql.Connection connection = gofback.jdbc.Connector.getConnection();
			initializeSchema(connection);
			connection.close();
			System.out.println("Schema initialization completed successfully!");
		} catch (Exception e) {
			System.err.println("Failed to initialize schema: " + e.getMessage());
			e.printStackTrace();
		}
	}
}