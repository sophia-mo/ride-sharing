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
    private static com.zaxxer.hikari.HikariDataSource dataSource;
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
    
    public static synchronized Connection getConnection() throws SQLException {
        if (dataSource == null) {
            initPool();
        }
        Connection connection = dataSource.getConnection();
        String schema = getEnvVar(PROPERTY_DB_SCHEMA, "gof_ride_share");
        if (schema != null && !schema.isEmpty()) {
            try {
                connection.setSchema(schema);
            } catch (SQLException e) {
                // Fallback for drivers not supporting setSchema reliably
                try (Statement stmt = connection.createStatement()) {
                    stmt.execute("SET search_path TO " + schema + ", public");
                } catch (SQLException ignored) {
                    // leave as is; caller may still succeed if fully qualified
                }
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
            // Do NOT set 'options' for Neon pooler (unsupported). We enforce schema via
            // connectionInitSql and per-borrow setSchema fallback.
        }
        
        // Get SSL settings from environment variables
        props.setProperty("ssl", getEnvVar(PROPERTY_DB_SSL, "true"));
        String sslMode = getEnvVar(PROPERTY_DB_SSLMODE, "require");
        if (sslMode != null && !sslMode.isEmpty()) {
            props.setProperty("sslmode", sslMode);
        }
        
        return props;
    }
    
    private static void initPool() {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("PostgreSQL JDBC driver not found", e);
        }

        String url = buildConnectionUrl();
        Properties props = buildConnectionProperties();

        com.zaxxer.hikari.HikariConfig config = new com.zaxxer.hikari.HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(props.getProperty("user"));
        config.setPassword(props.getProperty("password"));

        // Pool sizing – keep conservative to avoid Neon connection limits
        config.setMaximumPoolSize(Integer.parseInt(System.getProperty("DB_POOL_MAX", System.getenv().getOrDefault("DB_POOL_MAX", "20"))));
        config.setMinimumIdle(Integer.parseInt(System.getProperty("DB_POOL_MIN", System.getenv().getOrDefault("DB_POOL_MIN", "2"))));
        config.setIdleTimeout(30000);
        config.setConnectionTimeout(15000);
        config.setValidationTimeout(5000);
        // Leak detection: log stack traces for connections held > 10s
        config.setLeakDetectionThreshold(10000);

        // Ensure schema is set per connection
        String schema = getEnvVar(PROPERTY_DB_SCHEMA, "gof_ride_share");
        if (schema != null && !schema.isEmpty()) {
            config.setConnectionInitSql("SET search_path TO " + schema + ", public");
            // Also pass JDBC currentSchema to driver so pooled connections retain it
            config.addDataSourceProperty("currentSchema", schema);
        }

        // Pass through all driver properties EXCEPT 'options' which Neon pooler rejects
        for (String name : props.stringPropertyNames()) {
            if ("options".equalsIgnoreCase(name)) continue;
            String value = props.getProperty(name);
            if (value != null) config.addDataSourceProperty(name, value);
        }

        // Validation query to fail fast if connections lose schema
        config.setConnectionTestQuery("SELECT 1");

        dataSource = new com.zaxxer.hikari.HikariDataSource(config);
    }

    public static String getConfiguredSchema() {
        return getEnvVar(PROPERTY_DB_SCHEMA, "gof_ride_share");
    }
}
