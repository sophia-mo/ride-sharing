package gofback.jdbc;

import org.apache.commons.configuration2.Configuration;
import org.apache.commons.configuration2.PropertiesConfiguration;
import org.apache.commons.configuration2.builder.FileBasedConfigurationBuilder;
import org.apache.commons.configuration2.builder.fluent.Parameters;
import org.apache.commons.configuration2.ex.ConfigurationException;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class Connector {
    private static Configuration config;
    // private static final String DEFAULT_CONFIG_FILE = "database.properties";
    // private static final String LOCAL_CONFIG_FILE = "database-local.properties";
    private static final String PROPERTY_JDBC_URI = "jdbc.uri";  
    private static final String PROPERTY_JDBC_USERNAME = "jdbc.username";  
    private static final String PROPERTY_JDBC_PASSWORD = "jdbc.password"; 
    private static final String PROPERTY_JDBC_SCHEMA = "jdbc.schema";
    private static final String PROPERTY_JDBC_SSL = "jdbc.ssl";
    private static final String PROPERTY_JDBC_SSLMODE = "jdbc.sslmode";
    
    // static {
    //     loadConfiguration();
    // }
    
    // private static void loadConfiguration() {
    //     try {
    //         // Try to load local configuration first (for development)
    //         File localConfig = new File("src/main/resources/" + LOCAL_CONFIG_FILE);
    //         if (localConfig.exists()) {
    //             FileBasedConfigurationBuilder<PropertiesConfiguration> builder = 
    //                 new FileBasedConfigurationBuilder<PropertiesConfiguration>(PropertiesConfiguration.class)
    //                     .configure(new Parameters().fileBased().setFile(localConfig));
    //             config = builder.getConfiguration();
    //         } else {
    //             // Fall back to default configuration
    //             FileBasedConfigurationBuilder<PropertiesConfiguration> builder = 
    //                 new FileBasedConfigurationBuilder<PropertiesConfiguration>(PropertiesConfiguration.class)
    //                     .configure(new Parameters().fileBased().setFile(new File("src/main/resources/" + DEFAULT_CONFIG_FILE)));
    //             config = builder.getConfiguration();
    //         }
    //     } catch (ConfigurationException e) {
    //         System.err.println("Failed to load database configuration: " + e.getMessage());
    //         e.printStackTrace();
    //     }
    // }
    
    public static Connection getConnection() throws SQLException {
        try {
            // Load the PostgreSQL JDBC driver
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("PostgreSQL JDBC driver not found.");
            e.printStackTrace();
            throw new SQLException("PostgreSQL JDBC driver not found", e);
        }
        
        if (config == null) {
            throw new SQLException("Database configuration not loaded");
        }
        
        // Build connection URL and properties
        String url = buildConnectionUrl();
        Properties props = buildConnectionProperties();
        
        return DriverManager.getConnection(url, props);
    }
    
    private static String buildConnectionUrl() {

        // String host = config.getString("db.host", "localhost");
        // String port = config.getString("db.port", "5432");
        // String database = config.getString("db.name", "gof");
        // String host = System.getProperty("db.host", "localhost");
        // String port = System.getProperty("db.port", "5432");
        // String database = System.getProperty("db.name", "gof");
        // use neon for debugging, get from database-dev.properties
        // String host = config.getString("db.host", "");
        // String port = config.getString("db.port", "5432");
        // String database = config.getString("db.name", "gof");
        String url = System.getProperty(PROPERTY_JDBC_URI, "");
        fmt.Println("URL:", os.Getenv("JAVA_OPTS"))
        return String.format("%s", url);
    }
    
    private static Properties buildConnectionProperties() {
        Properties props = new Properties();
        
        // User credentials
        // props.setProperty("user", config.getString("db.username", ""));
        props.setProperty("user", System.getProperty(PROPERTY_JDBC_USERNAME, ""));
        
        // props.setProperty("password", config.getString("db.password", ""));
        props.setProperty("password", System.getProperty(PROPERTY_JDBC_PASSWORD, ""));
        
        // Schema selection (PostgreSQL supports currentSchema)
        // String schema = config.getString("db.schema", "gof_ride_share");
        String schema = System.getProperty(PROPERTY_JDBC_SCHEMA, "gof_ride_share");
        if (schema != null && !schema.isEmpty()) {
            props.setProperty("currentSchema", schema);
        }
        
        // SSL settings (self-hosted DBs often disable SSL)
        // props.setProperty("ssl", config.getString("db.ssl", "false"));
        props.setProperty("ssl", System.getProperty(PROPERTY_JDBC_SSL, "false"));
        // String sslMode = config.getString("db.sslmode", "disable");
        String sslMode = System.getProperty(PROPERTY_JDBC_SSLMODE, "disable");
        if (sslMode != null && !sslMode.isEmpty()) {
            props.setProperty("sslmode", sslMode);
        }
        
        return props;
    }
    
    /**
     * Reload configuration (useful for testing or when config changes)
     */
    // public static void reloadConfiguration() {
    //     loadConfiguration();
    // }

    public static String getConfiguredSchema() {
        if (config == null) {
            return "gof_ride_share";
        }
        // return config.getString("db.schema", "gof_ride_share");
        return System.getProperty(PROPERTY_JDBC_SCHEMA, "gof_ride_share");
    }
}
