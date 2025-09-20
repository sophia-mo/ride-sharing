package gofback.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.nio.file.Files;
import java.nio.file.Paths;
import io.github.cdimascio.dotenv.Dotenv;

public class Connector {
    private static final String PROPERTY_DB_URL = "DB_URL";
    private static final String PROPERTY_DB_USERNAME = "DB_USERNAME";
    private static final String PROPERTY_DB_PASSWORD = "DB_PASSWORD";
    private static final String PROPERTY_DB_SCHEMA = "DB_SCHEMA";
    private static final String PROPERTY_DB_SSL = "DB_SSL";
    private static final String PROPERTY_DB_SSLMODE = "DB_SSLMODE";
    private static final String PROPERTY_ENVIRONMENT = "ENVIRONMENT";

    private static final String RENDER_ENV_FILE = "/etc/secrets/.env";

    private static Dotenv dotenv;
    private static boolean isRenderDeployment;

    static {
        String environment = System.getProperty(PROPERTY_ENVIRONMENT, System.getenv(PROPERTY_ENVIRONMENT));
        if (environment == null) environment = "production"; // Default to production

        isRenderDeployment = "production".equals(environment) && Files.exists(Paths.get(RENDER_ENV_FILE));

        if (isRenderDeployment) {
            // Render deployment: use /etc/secrets/.env
            dotenv = Dotenv.configure()
                    .directory("/etc/secrets/")
                    .filename(".env")
                    .ignoreIfMissing()
                    .load();
        } else {
            // Local development: use environment-specific .env files
            String envFile = ".env." + environment;
            dotenv = Dotenv.configure()
                    .filename(envFile)
                    .ignoreIfMissing()
                    .load();

            // Fallback to default .env if environment-specific file doesn't exist
            if (dotenv.get("DB_URL") == null) {
                dotenv = Dotenv.configure()
                        .filename(".env")
                        .ignoreIfMissing()
                        .load();
            }
        }
    }
    
    private static String getEnvVar(String key) {
        return getEnvVar(key, null);
    }
    
    private static String getEnvVar(String key, String defaultValue) {
        String value = null;

        // Check system properties first (for programmatic setting)
        value = System.getProperty(key);

        if (value == null && dotenv != null) {
            value = dotenv.get(key);
        }

        if (value == null) {
            value = System.getenv(key);
        }

        return value != null ? value : defaultValue;
    }

    public static void printProperties() {
        String environment = getEnvVar(PROPERTY_ENVIRONMENT, "local");
        System.out.println("Environment: " + environment);
        System.out.println("Is Render Deployment: " + isRenderDeployment);
        System.out.println("DB URL: " + getEnvVar(PROPERTY_DB_URL));
        System.out.println("DB Username: " + getEnvVar(PROPERTY_DB_USERNAME));
        System.out.println("DB Password: " + getEnvVar(PROPERTY_DB_PASSWORD));
        System.out.println("DB Schema: " + getEnvVar(PROPERTY_DB_SCHEMA));
        System.out.println("DB SSL: " + getEnvVar(PROPERTY_DB_SSL));
    }

    public static String getCurrentEnvironment() {
        return getEnvVar(PROPERTY_ENVIRONMENT, "production");
    }
    
    public static Connection getConnection() throws SQLException {
//         printProperties();
        try {
            // Load the PostgreSQL JDBC driver
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("PostgreSQL JDBC driver not found.");
            e.printStackTrace();
            throw new SQLException("PostgreSQL JDBC driver not found", e);
        }

        // Configuration loaded from environment variables

        // Build connection URL and properties
        String url = buildConnectionUrl();
        Properties props = buildConnectionProperties();

        Connection connection = DriverManager.getConnection(url, props);

        // Set search_path after connection for Neon compatibility
        String schema = getEnvVar(PROPERTY_DB_SCHEMA, "gof_ride_share");
        if (schema != null && !schema.isEmpty()) {
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("SET search_path TO " + schema + ", public");
            } catch (SQLException e) {
                System.err.println("Warning: Could not set search_path: " + e.getMessage());
                // Don't throw - continue with connection
            }
        }

        return connection;
    }
    
    private static String buildConnectionUrl() {
        String url = getEnvVar(PROPERTY_DB_URL);
        if (url == null || url.isEmpty()) {
            throw new RuntimeException("DB_URL environment variable is required");
        }
        return url;
    }
    
    private static Properties buildConnectionProperties() {
        Properties props = new Properties();
        
        // Get credentials from environment variables (from .env file or Docker environment)
        String username = getEnvVar(PROPERTY_DB_USERNAME);
        String password = getEnvVar(PROPERTY_DB_PASSWORD);
        if (username == null || username.isEmpty()) {
            throw new RuntimeException("DB_USERNAME environment variable is required");
        }
        if (password == null || password.isEmpty()) {
            throw new RuntimeException("DB_PASSWORD environment variable is required");
        }
        props.setProperty("user", username);
        props.setProperty("password", password);
        
        // Get schema from environment variables
        String schema = getEnvVar(PROPERTY_DB_SCHEMA, "gof_ride_share");
        if (schema != null && !schema.isEmpty()) {
            props.setProperty("currentSchema", schema);
            // Note: Neon doesn't support search_path in options, will set it after connection
        }
        
        // Get SSL settings from environment variables
        props.setProperty("ssl", getEnvVar(PROPERTY_DB_SSL, "true"));
        String sslMode = getEnvVar(PROPERTY_DB_SSLMODE, "require");
        if (sslMode != null && !sslMode.isEmpty()) {
            props.setProperty("sslmode", sslMode);
        }
        
        return props;
    }
    

    public static String getConfiguredSchema() {
        return getEnvVar(PROPERTY_DB_SCHEMA, "gof_ride_share");
    }
}
