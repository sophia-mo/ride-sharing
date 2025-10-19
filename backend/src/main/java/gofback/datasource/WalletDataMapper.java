package gofback.datasource;

import gofback.domain.Wallet;
import gofback.jdbc.Connector;

import java.math.BigDecimal;
import java.sql.*;
import java.util.UUID;

/**
 * Data Mapper for Wallet entities.
 */
public class WalletDataMapper {

    /**
     * Create a new wallet for a user with default balance
     */
    public boolean createWalletForUser(String userId) {
        return createWalletForUser(userId, new BigDecimal("100.00"), "AUD");
    }

    /**
     * Create a new wallet for a user with specified balance and currency
     */
    public boolean createWalletForUser(String userId, BigDecimal balance, String currency) {
        String walletId = UUID.randomUUID().toString();
        Wallet wallet = new Wallet(walletId, balance, currency, userId);
        return save(wallet);
    }

    /**
     * Save a wallet to the database
     */
    public boolean save(Wallet wallet) {
        String sql = """
            INSERT INTO wallet (id, balance, currency, user_id)
            VALUES (?, ?, ?, ?)
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, wallet.getId());
            stmt.setBigDecimal(2, wallet.getBalance());
            stmt.setString(3, wallet.getCurrency());
            stmt.setString(4, wallet.getUserId());

            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error saving wallet: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update wallet balance
     */
    public boolean updateBalance(String userId, BigDecimal newBalance) {
        String sql = """
            UPDATE wallet SET balance = ? WHERE user_id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setBigDecimal(1, newBalance);
            stmt.setString(2, userId);

            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error updating wallet balance: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update wallet balance using provided connection (for transaction support)
     */
    public boolean updateBalance(String userId, BigDecimal newBalance, Connection conn) throws SQLException {
        String sql = "UPDATE wallet SET balance = ? WHERE user_id = ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBigDecimal(1, newBalance);
            stmt.setString(2, userId);

            int result = stmt.executeUpdate();
            return result > 0;
        }
    }

    /**
     * Find wallet by user ID
     */
    public Wallet findByUserId(String userId) {
        String sql = """
            SELECT id, balance, currency, user_id
            FROM wallet
            WHERE user_id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToWallet(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding wallet by user ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Check if user has a wallet
     */
    public boolean userHasWallet(String userId) {
        String sql = """
            SELECT 1 FROM wallet WHERE user_id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();
            return rs.next();

        } catch (SQLException e) {
            System.err.println("Error checking wallet existence: " + e.getMessage());
            return false;
        }
    }

    /**
     * Delete wallet (for testing purposes)
     */
    public boolean delete(String userId) {
        String sql = """
            DELETE FROM wallet WHERE user_id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error deleting wallet: " + e.getMessage());
            return false;
        }
    }

    /**
     * Map ResultSet to Wallet object
     */
    private Wallet mapResultSetToWallet(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        BigDecimal balance = rs.getBigDecimal("balance");
        String currency = rs.getString("currency");
        String userId = rs.getString("user_id");

        return new Wallet(id, balance, currency, userId);
    }
}