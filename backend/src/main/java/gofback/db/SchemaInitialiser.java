package gofback.db;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class SchemaInitialiser {

	public static void initializeSchema(Connection connection) {
		// Default to the requested schema name when not provided explicitly
		initializeSchema(connection, "gof_ride_share");
	}

	public static void initializeSchema(Connection connection, String schemaName) {
		boolean originalAutoCommit = false;
		try {
			originalAutoCommit = connection.getAutoCommit();
			connection.setAutoCommit(false);

			// Always ensure schema exists
			ensureSchemaExists(connection, schemaName);

			// Dynamically check schema completeness and update if needed
			if (!isSchemaComplete(connection, schemaName)) {
				System.out.println("Schema '" + schemaName + "' requires updates. Executing schema script...");
				executeSchemaScript(connection, schemaName);
				System.out.println("Database schema updated successfully in schema '" + schemaName + "'.");
			} else {
				System.out.println("Schema '" + schemaName + "' is up to date. No changes needed.");
			}

			connection.commit();

		} catch (SQLException e) {
			try {
				connection.rollback();
			} catch (SQLException rollbackEx) {
				System.err.println("Failed to rollback: " + rollbackEx.getMessage());
			}
			System.err.println("Failed during schema initialisation: " + e.getMessage());
			throw new RuntimeException("Schema initialization failed", e);
		} finally {
			try {
				connection.setAutoCommit(originalAutoCommit);
			} catch (SQLException e) {
				System.err.println("Failed to restore auto-commit: " + e.getMessage());
			}
		}
	}

	private static void ensureSchemaExists(Connection connection, String schemaName) throws SQLException {
		try (Statement stmt = connection.createStatement()) {
			stmt.execute("CREATE SCHEMA IF NOT EXISTS " + quoteIdentifier(schemaName));
			stmt.execute("SET search_path TO " + quoteIdentifier(schemaName));
		}
	}

	private static boolean isSchemaComplete(Connection connection, String schemaName) {
		try {
			// Parse schema.sql to extract table names dynamically
			java.util.Set<String> expectedTables = extractTableNamesFromSchema();

			// Check which tables actually exist
			java.util.Set<String> existingTables = getExistingTables(connection, schemaName);

			// Log the comparison for debugging
			System.out.println("Expected tables: " + expectedTables);
			System.out.println("Existing tables: " + existingTables);

			return existingTables.containsAll(expectedTables);

		} catch (Exception e) {
			System.err.println("Error checking schema completeness: " + e.getMessage());
			// If we can't check, assume it needs update to be safe
			return false;
		}
	}

	private static java.util.Set<String> extractTableNamesFromSchema() {
		java.util.Set<String> tableNames = new java.util.HashSet<>();

		try (InputStream is = SchemaInitialiser.class.getClassLoader().getResourceAsStream("schema.sql");
			 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

			if (is == null) {
				throw new RuntimeException("schema.sql not found in resources");
			}

			String line;
			while ((line = reader.readLine()) != null) {
				line = line.trim().toUpperCase();
				if (line.startsWith("CREATE TABLE IF NOT EXISTS ") || line.startsWith("CREATE TABLE ")) {
					// Extract table name from CREATE TABLE statement
					String[] parts = line.split("\\s+");
					for (int i = 0; i < parts.length - 1; i++) {
						if (parts[i].equals("TABLE") && !parts[i + 1].equals("IF")) {
							String tableName = parts[i + 1].toLowerCase();
							// Remove schema prefix if present
							if (tableName.contains(".")) {
								tableName = tableName.substring(tableName.lastIndexOf(".") + 1);
							}
							// Remove parentheses if present
							if (tableName.contains("(")) {
								tableName = tableName.substring(0, tableName.indexOf("("));
							}
							tableNames.add(tableName);
							break;
						} else if (parts[i].equals("EXISTS")) {
							String tableName = parts[i + 1].toLowerCase();
							if (tableName.contains(".")) {
								tableName = tableName.substring(tableName.lastIndexOf(".") + 1);
							}
							if (tableName.contains("(")) {
								tableName = tableName.substring(0, tableName.indexOf("("));
							}
							tableNames.add(tableName);
							break;
						}
					}
				}
			}
		} catch (Exception e) {
			System.err.println("Error parsing schema.sql: " + e.getMessage());
			throw new RuntimeException("Failed to parse schema.sql", e);
		}

		return tableNames;
	}

	private static java.util.Set<String> getExistingTables(Connection connection, String schemaName) throws SQLException {
		java.util.Set<String> existingTables = new java.util.HashSet<>();

		String sql = "SELECT table_name FROM information_schema.tables WHERE table_schema = ?";
		try (PreparedStatement ps = connection.prepareStatement(sql)) {
			ps.setString(1, schemaName);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					existingTables.add(rs.getString("table_name").toLowerCase());
				}
			}
		}

		return existingTables;
	}

	private static void executeSchemaScript(Connection connection, String schemaName) throws SQLException {
		try (Statement statement = connection.createStatement();
			 InputStream is = SchemaInitialiser.class.getClassLoader().getResourceAsStream("schema.sql");
			 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

			if (is == null) {
				throw new RuntimeException("schema.sql file not found in resources");
			}

			StringBuilder sqlScript = new StringBuilder();
			String line;
			while ((line = reader.readLine()) != null) {
				sqlScript.append(line).append("\n");
			}

			// Split by semicolon and execute each statement
			String[] statements = sqlScript.toString().split(";");
			for (String sql : statements) {
				sql = sql.trim();
				if (sql.length() > 0) {
					try {
						statement.execute(sql);
					} catch (SQLException e) {
						System.err.println("Error executing SQL: " + sql.substring(0, Math.min(100, sql.length())) + "...");
						System.err.println("Error: " + e.getMessage());
						throw e;
					}
				}
			}

		} catch (Exception e) {
			System.err.println("Error reading schema file: " + e.getMessage());
			throw new RuntimeException("Failed to execute schema script", e);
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