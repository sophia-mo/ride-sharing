package gofback.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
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
    
    private static final String RENDER_ENV_FILE = "/etc/secrets/.env";
    
    private static Dotenv renderDotenv;
    private static boolean isRenderDeployment;
    
    static {
        isRenderDeployment = Files.exists(Paths.get(RENDER_ENV_FILE));
        
        if (isRenderDeployment) {
            renderDotenv = Dotenv.configure()
                    .directory("/etc/secrets/")
                    .filename(".env")
                    .ignoreIfMissing()
                    .load();
        }
    }
    
    private static String getEnvVar(String key) {
        return getEnvVar(key, null);
    }
    
    private static String getEnvVar(String key, String defaultValue) {
        String value = null;
        
        if (isRenderDeployment && renderDotenv != null) {
            value = renderDotenv.get(key);
        }
        
        if (value == null) {
            value = System.getenv(key);
        }
        
        return value != null ? value : defaultValue;
    }

    public static void printProperties() {
        System.out.println("DB URL: " + getEnvVar(PROPERTY_DB_URL));
        System.out.println("DB Username: " + getEnvVar(PROPERTY_DB_USERNAME));
        System.out.println("DB Password: " + getEnvVar(PROPERTY_DB_PASSWORD));
        System.out.println("DB Schema: " + getEnvVar(PROPERTY_DB_SCHEMA));
        System.out.println("DB SSL: " + getEnvVar(PROPERTY_DB_SSL));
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
        
        return DriverManager.getConnection(url, props);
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
