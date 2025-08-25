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
    private static final String PROPERTY_DB_URL = "DB_URL";  
    private static final String PROPERTY_DB_USERNAME = "DB_USERNAME";  
    private static final String PROPERTY_DB_PASSWORD = "DB_PASSWORD"; 
    private static final String PROPERTY_DB_SCHEMA = "DB_SCHEMA";
    private static final String PROPERTY_DB_SSL = "DB_SSL";
    private static final String PROPERTY_DB_SSLMODE = "DB_SSLMODE";

    static {
        // printProperties();
    }

    public static void printProperties() {
        System.out.println("DB URL: " + System.getProperty(PROPERTY_DB_URL));
        System.out.println("DB Username: " + System.getProperty(PROPERTY_DB_USERNAME));
        System.out.println("DB Password: " + System.getProperty(PROPERTY_DB_PASSWORD));
        System.out.println("DB Schema: " + System.getProperty(PROPERTY_DB_SCHEMA));
        System.out.println("DB SSL: " + System.getProperty(PROPERTY_DB_SSL));
    }
    
    public static Connection getConnection() throws SQLException {
        // printProperties();
        try {
            // Load the PostgreSQL JDBC driver
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("PostgreSQL JDBC driver not found.");
            e.printStackTrace();
            throw new SQLException("PostgreSQL JDBC driver not found", e);
        }
        
        // Configuration is now hard-coded, no need to check config
        
        // Build connection URL and properties
        String url = buildConnectionUrl();
        Properties props = buildConnectionProperties();
        
        return DriverManager.getConnection(url, props);
    }
    
    private static String buildConnectionUrl() {
        String url = System.getProperty(PROPERTY_DB_URL, "jdbc:postgresql://dpg-d2jkabndiees73cbn500-a.singapore-postgres.render.com:5432/gof");
        System.out.println("URL:////////////////////////////////////////////" + url);
        return url;
    }
    
    private static Properties buildConnectionProperties() {
        Properties props = new Properties();
        
        // Get credentials from system properties (set via environment variables in Dockerfile)
        props.setProperty("user", System.getProperty(PROPERTY_DB_USERNAME, "gof_owner"));
        props.setProperty("password", System.getProperty(PROPERTY_DB_PASSWORD, "Fl9tWjEtwKASd2nbmOGV6x2Jlv3WTB2E"));
        
        // Get schema from system properties
        String schema = System.getProperty(PROPERTY_DB_SCHEMA, "gof_ride_share");
        if (schema != null && !schema.isEmpty()) {
            props.setProperty("currentSchema", schema);
        }
        
        // Get SSL settings from system properties
        props.setProperty("ssl", System.getProperty(PROPERTY_DB_SSL, "true"));
        String sslMode = System.getProperty(PROPERTY_DB_SSLMODE, "require");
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
        return System.getProperty(PROPERTY_DB_SCHEMA, "gof_ride_share");
    }
}
