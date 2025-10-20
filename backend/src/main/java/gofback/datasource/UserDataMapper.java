package gofback.datasource;

import gofback.domain.User;
import gofback.jdbc.Connector;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Mapper for User entities.
 * Handles database operations for the app_user table.
 */
public class UserDataMapper {

    /**
     * Save a new user to the database
     */
    public boolean save(User user) {
        String sql = """
            INSERT INTO app_user (id, name, email, password, role)
            VALUES (?, ?, ?, ?, ?)
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, user.getId());
            stmt.setString(2, user.getName());
            stmt.setString(3, user.getEmail());
            stmt.setString(4, user.getPassword());
            stmt.setString(5, user.getRole());

            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error saving user: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update an existing user in the database
     */
    public boolean update(User user) {
        String sql = """
            UPDATE app_user
            SET name = ?, email = ?, password = ?, role = ?
            WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, user.getName());
            stmt.setString(2, user.getEmail());
            stmt.setString(3, user.getPassword());
            stmt.setString(4, user.getRole());
            stmt.setString(5, user.getId());

            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error updating user: " + e.getMessage());
            return false;
        }
    }

    /**
     * Find user by ID
     */
    public User findById(String userId) {
        String sql = """
            SELECT id, name, email, password, role
            FROM app_user
            WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToUser(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding user by ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Find user by email (used for authentication)
     */
    public User findByEmail(String email) {
        String sql = """
            SELECT id, name, email, password, role
            FROM app_user
            WHERE email = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToUser(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding user by email: " + e.getMessage());
        }

        return null;
    }

    /**
     * Get all users
     */
    public List<User> getAllUsers() {
        String sql = """
            SELECT id, name, email, password, role
            FROM app_user
            ORDER BY name ASC
        """;

        List<User> users = new ArrayList<>();

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                users.add(mapResultSetToUser(rs));
            }

        } catch (SQLException e) {
            System.err.println("Error retrieving all users: " + e.getMessage());
        }

        return users;
    }

    /**
     * Get users by role
     */
    public List<User> getUsersByRole(String role) {
        String sql = """
            SELECT id, name, email, password, role
            FROM app_user
            WHERE role = ?
            ORDER BY name ASC
        """;

        List<User> users = new ArrayList<>();

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, role);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                users.add(mapResultSetToUser(rs));
            }

        } catch (SQLException e) {
            System.err.println("Error retrieving users by role: " + e.getMessage());
        }

        return users;
    }

    /**
     * Check if user exists by email
     */
    public boolean existsByEmail(String email) {
        String sql = """
            SELECT 1 FROM app_user WHERE email = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();
            return rs.next();

        } catch (SQLException e) {
            System.err.println("Error checking user existence by email: " + e.getMessage());
            return false;
        }
    }

    /**
     * Check if user exists by ID
     */
    public boolean existsById(String userId) {
        String sql = """
            SELECT 1 FROM app_user WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();
            return rs.next();

        } catch (SQLException e) {
            System.err.println("Error checking user existence by ID: " + e.getMessage());
            return false;
        }
    }

    /**
     * Delete user
     */
    public boolean delete(String userId) {
        String sql = """
            DELETE FROM app_user WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error deleting user: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update user password
     */
    public boolean updatePassword(String userId, String newPassword) {
        String sql = """
            UPDATE app_user
            SET password = ?
            WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, newPassword);
            stmt.setString(2, userId);

            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error updating user password: " + e.getMessage());
            return false;
        }
    }

    /**
     * Get user role by user ID
     */
    public String getUserRole(String userId) {
        String sql = """
            SELECT role
            FROM app_user
            WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getString("role");
            }

        } catch (SQLException e) {
            System.err.println("Error getting user role: " + e.getMessage());
        }

        return null;
    }

    /**
     * Data Mapper: Map ResultSet to User object
     */
    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String name = rs.getString("name");
        String email = rs.getString("email");
        String password = rs.getString("password");
        String role = rs.getString("role");

        return new User(id, name, email, password, role);
    }
}