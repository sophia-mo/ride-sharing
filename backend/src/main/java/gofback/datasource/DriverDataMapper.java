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
     * Find driver by ID
     */
    public Driver findById(String driverId) {
        String sql = """
            SELECT u.id, u.name, u.email, u.password
            FROM app_user u
            INNER JOIN driver d ON u.id = d.id
            WHERE u.id = ? AND u.role = 'DRIVER'
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, driverId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToDriver(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding driver by ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Find driver by email
     */
    public Driver findByEmail(String email) {
        String sql = """
            SELECT u.id, u.name, u.email, u.password
            FROM app_user u
            INNER JOIN driver d ON u.id = d.id
            WHERE u.email = ? AND u.role = 'DRIVER'
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToDriver(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding driver by email: " + e.getMessage());
        }

        return null;
    }

    /**
     * Check if driver exists
     */
    public boolean exists(String driverId) {
        String sql = """
            SELECT 1 FROM driver WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, driverId);
            ResultSet rs = stmt.executeQuery();
            return rs.next();

        } catch (SQLException e) {
            System.err.println("Error checking driver existence: " + e.getMessage());
            return false;
        }
    }

    /**
     * Data Mapper: Map ResultSet to Driver object
     */
    private Driver mapResultSetToDriver(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String name = rs.getString("name");
        String email = rs.getString("email");
        String password = rs.getString("password");

        return new Driver(id, name, email, password);
    }

    /**
     * Save a new driver to the database with complete user data
     * Creates entries in app_user, driver, and wallet tables
     */
    public boolean saveDriverWithUserData(String userId, String name, String email, String password, Driver driver) {
        String userSql = """
            INSERT INTO app_user (id, name, email, password, role)
            VALUES (?, ?, ?, ?, 'DRIVER')
            ON CONFLICT (email) DO NOTHING
        """;

        String driverSql = """
            INSERT INTO driver (id)
            VALUES (?)
            ON CONFLICT (id) DO NOTHING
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
                ON CONFLICT (user_id) DO NOTHING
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
            // If another concurrent request created the same user/email, treat as no-op
            if ("23505".equals(e.getSQLState())) { // unique_violation
                return true;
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