package gofback.datasource;

import gofback.domain.Rider;
import gofback.jdbc.Connector;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Mapper for Rider entities.
 * Implements Data Mapper pattern with explicit object-relational mapping.
 *
 * This DataMapper handles both app_user and rider table operations since
 * Rider inherits from app_user in the database schema.
 */
public class RiderDataMapper {

    /**
     * Save a new rider to the database
     * Creates entries in both app_user and rider tables
     */
    public boolean save(Rider rider) {
        return saveRiderWithUserData(rider.getId(), rider.getName(), rider.getEmail(), rider.getPassword(), rider);
    }

    /**
     * Save a new rider to the database with complete user data
     * Creates entries in app_user, rider, and wallet tables
     */
    public boolean saveRiderWithUserData(String userId, String name, String email, String password, Rider rider) {
        String userSql = """
            INSERT INTO app_user (id, name, email, password, role)
            VALUES (?, ?, ?, ?, 'RIDER')
            ON CONFLICT (email) DO NOTHING
        """;

        String riderSql = """
            INSERT INTO rider (id)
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

            // Insert into rider table
            try (PreparedStatement riderStmt = conn.prepareStatement(riderSql)) {
                riderStmt.setString(1, rider.getId());
                riderStmt.executeUpdate();
            }

            // Create wallet for the new rider (using same connection/transaction)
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
            System.err.println("Error saving rider: " + e.getMessage());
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

    /**
     * Update an existing rider in the database
     */
    public boolean update(Rider rider) {
        String sql = """
            UPDATE app_user
            SET name = ?, email = ?
            WHERE id = ? AND role = 'RIDER'
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, rider.getName());
            stmt.setString(2, rider.getEmail());
            stmt.setString(3, rider.getId());

            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error updating rider: " + e.getMessage());
            return false;
        }
    }

    /**
     * Find rider by ID
     */
    public Rider findById(String riderId) {
        String sql = """
            SELECT u.id, u.name, u.email, u.password,
                   COUNT(r.id) as total_rides,
                   COALESCE(SUM(r.fare_estimate), 0) as total_spent
            FROM app_user u
            INNER JOIN rider rd ON u.id = rd.id
            LEFT JOIN ride r ON rd.id = r.rider_id AND r.status = 'COMPLETED'
            WHERE u.id = ? AND u.role = 'RIDER'
            GROUP BY u.id, u.name, u.email, u.password
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, riderId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToRider(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding rider by ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Find rider by email
     */
    public Rider findByEmail(String email) {
        String sql = """
            SELECT u.id, u.name, u.email, u.password,
                   COUNT(r.id) as total_rides,
                   COALESCE(SUM(r.fare_estimate), 0) as total_spent
            FROM app_user u
            INNER JOIN rider rd ON u.id = rd.id
            LEFT JOIN ride r ON rd.id = r.rider_id AND r.status = 'COMPLETED'
            WHERE u.email = ? AND u.role = 'RIDER'
            GROUP BY u.id, u.name, u.email, u.password
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToRider(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding rider by email: " + e.getMessage());
        }

        return null;
    }

    /**
     * Get all riders
     */
    public List<Rider> getAllRiders() {
        String sql = """
            SELECT u.id, u.name, u.email, u.password,
                   COUNT(r.id) as total_rides,
                   COALESCE(SUM(r.fare_estimate), 0) as total_spent
            FROM app_user u
            INNER JOIN rider rd ON u.id = rd.id
            LEFT JOIN ride r ON rd.id = r.rider_id AND r.status = 'COMPLETED'
            WHERE u.role = 'RIDER'
            GROUP BY u.id, u.name, u.email, u.password
            ORDER BY u.name ASC
        """;

        List<Rider> riders = new ArrayList<>();

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                riders.add(mapResultSetToRider(rs));
            }

        } catch (SQLException e) {
            System.err.println("Error retrieving all riders: " + e.getMessage());
        }

        return riders;
    }

    /**
     * Get riders by status (frequent, premium, etc.)
     */
    public List<Rider> getRidersByMinimumRides(int minimumRides) {
        String sql = """
            SELECT u.id, u.name, u.email, u.password,
                   COUNT(r.id) as total_rides,
                   COALESCE(SUM(r.fare_estimate), 0) as total_spent
            FROM app_user u
            INNER JOIN rider rd ON u.id = rd.id
            LEFT JOIN ride r ON rd.id = r.rider_id AND r.status = 'COMPLETED'
            WHERE u.role = 'RIDER'
            GROUP BY u.id, u.name, u.email, u.password
            HAVING COUNT(r.id) >= ?
            ORDER BY COUNT(r.id) DESC
        """;

        List<Rider> riders = new ArrayList<>();

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, minimumRides);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                riders.add(mapResultSetToRider(rs));
            }

        } catch (SQLException e) {
            System.err.println("Error retrieving riders by minimum rides: " + e.getMessage());
        }

        return riders;
    }

    /**
     * Get top spending riders
     */
    public List<Rider> getTopSpendingRiders(int limit) {
        String sql = """
            SELECT u.id, u.name, u.email, u.password,
                   COUNT(r.id) as total_rides,
                   COALESCE(SUM(r.fare_estimate), 0) as total_spent
            FROM app_user u
            INNER JOIN rider rd ON u.id = rd.id
            LEFT JOIN ride r ON rd.id = r.rider_id AND r.status = 'COMPLETED'
            WHERE u.role = 'RIDER'
            GROUP BY u.id, u.name, u.email, u.password
            ORDER BY total_spent DESC
            LIMIT ?
        """;

        List<Rider> riders = new ArrayList<>();

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                riders.add(mapResultSetToRider(rs));
            }

        } catch (SQLException e) {
            System.err.println("Error retrieving top spending riders: " + e.getMessage());
        }

        return riders;
    }

    /**
     * Check if rider exists
     */
    public boolean exists(String riderId) {
        String sql = """
            SELECT 1 FROM rider WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, riderId);
            ResultSet rs = stmt.executeQuery();
            return rs.next();

        } catch (SQLException e) {
            System.err.println("Error checking rider existence: " + e.getMessage());
            return false;
        }
    }

    /**
     * Delete rider (for testing or admin purposes)
     * This will cascade delete due to foreign key constraints
     */
    public boolean delete(String riderId) {
        String sql = """
            DELETE FROM app_user WHERE id = ? AND role = 'RIDER'
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, riderId);
            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error deleting rider: " + e.getMessage());
            return false;
        }
    }

    /**
     * Data Mapper: Map ResultSet to Rider object
     */
    private Rider mapResultSetToRider(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String name = rs.getString("name");
        String email = rs.getString("email");
        String password = rs.getString("password");
        int totalRides = rs.getInt("total_rides");
        BigDecimal totalSpent = rs.getBigDecimal("total_spent");

        return new Rider(id, name, email, password, totalRides, totalSpent);
    }
}