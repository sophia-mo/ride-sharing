package gofback.datasource;

import gofback.domain.Driver;
import gofback.jdbc.Connector;

import java.sql.*;

/**
 * Data Mapper for Driver entities.
 * Handles both app_user and driver table operations.
 */
public class DriverDataMapper {

    /**
     * Save a new driver to the database
     * Creates entries in both app_user and driver tables
     */
    public boolean save(Driver driver) {
        return saveDriverWithUserData(driver.getUserId(), driver.getName(), driver.getEmail(), driver.getPassword(), driver);
    }

    /**
     * Save a new driver to the database with complete user data
     * Creates entries in app_user, driver, and wallet tables
     */
    public boolean saveDriverWithUserData(String userId, String name, String email, String password, Driver driver) {
        String userSql = """
            INSERT INTO app_user (id, name, email, password, role)
            VALUES (?, ?, ?, ?, 'DRIVER')
        """;

        String driverSql = """
            INSERT INTO driver (id)
            VALUES (?)
        """;

        Connection conn = null;
        try {
            conn = Connector.getConnection();
            conn.setAutoCommit(false); // Start transaction

            // Insert into app_user table
            try (PreparedStatement userStmt = conn.prepareStatement(userSql)) {
                userStmt.setString(1, userId);
                userStmt.setString(2, name);
                userStmt.setString(3, email);
                userStmt.setString(4, password);
                userStmt.executeUpdate();
            }

            // Insert into driver table
            try (PreparedStatement driverStmt = conn.prepareStatement(driverSql)) {
                driverStmt.setString(1, driver.getUserId());
                driverStmt.executeUpdate();
            }

            // Create wallet for the new driver (using same connection/transaction)
            String walletSql = """
                INSERT INTO wallet (id, balance, currency, user_id)
                VALUES (?, ?, ?, ?)
            """;
            try (PreparedStatement walletStmt = conn.prepareStatement(walletSql)) {
                walletStmt.setString(1, java.util.UUID.randomUUID().toString());
                walletStmt.setBigDecimal(2, new java.math.BigDecimal("100.00"));
                walletStmt.setString(3, "AUD");
                walletStmt.setString(4, userId);
                walletStmt.executeUpdate();
            }

            conn.commit(); // Commit transaction
            return true;

        } catch (SQLException e) {
            try {
                if (conn != null) conn.rollback(); // Rollback on error
            } catch (SQLException rollbackEx) {
                System.err.println("Rollback failed: " + rollbackEx.getMessage());
            }
            System.err.println("Error saving driver: " + e.getMessage());
            return false;
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true); // Reset auto-commit
                    conn.close();
                }
            } catch (SQLException e) {
                System.err.println("Error closing connection: " + e.getMessage());
            }
        }
    }
}