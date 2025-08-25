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

    static {
        // printProperties();
    }

    public static void printProperties() {
        System.out.println("JDBC URI: " + System.getProperty(PROPERTY_JDBC_URI));
        System.out.println("JDBC Username: " + System.getProperty(PROPERTY_JDBC_USERNAME));
        System.out.println("JDBC Password: " + System.getProperty(PROPERTY_JDBC_PASSWORD));
        System.out.println("JDBC Schema: " + System.getProperty(PROPERTY_JDBC_SCHEMA));
        System.out.println("JDBC SSL: " + System.getProperty(PROPERTY_JDBC_SSL));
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
        // Hard-coded database connection URL (credentials will be passed via Properties)
        String url = "jdbc:postgresql://dpg-d2jkabndiees73cbn500-a.singapore-postgres.render.com:5432/gof";
        System.out.println("URL:////////////////////////////////////////////" + url);
        return url;
    }
    
    private static Properties buildConnectionProperties() {
        Properties props = new Properties();
        
        // Hard-coded credentials based on your provided config
        props.setProperty("user", "gof_owner");
        props.setProperty("password", "Fl9tWjEtwKASd2nbmOGV6x2Jlv3WTB2E");
        
        // Hard-coded schema
        props.setProperty("currentSchema", "gof_ride_share");
        
        // Hard-coded SSL settings - SSL required by the database
        props.setProperty("ssl", "true");
        props.setProperty("sslmode", "require");
        
        return props;
    }
    
    /**
     * Reload configuration (useful for testing or when config changes)
     */
    // public static void reloadConfiguration() {
    //     loadConfiguration();
    // }

    public static String getConfiguredSchema() {
        // Hard-coded schema
        return "gof_ride_share";
    }
}
