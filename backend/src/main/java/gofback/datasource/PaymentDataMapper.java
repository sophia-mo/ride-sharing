package gofback.datasource;

import gofback.domain.Payment;
import gofback.jdbc.Connector;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Mapper for Payment entities.
 * Handles persistence operations for payment records.
 */
public class PaymentDataMapper {

    /**
     * Save a payment record to the database
     */
    public boolean save(Payment payment) {
        String sql = """
            INSERT INTO payment_record (id, amount, currency, paid_at, ride_id)
            VALUES (?, ?, ?, ?, ?)
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, payment.getId());
            stmt.setBigDecimal(2, payment.getAmount());
            stmt.setString(3, payment.getCurrency());
            stmt.setTimestamp(4, Timestamp.valueOf(payment.getPaidAt()));
            stmt.setString(5, payment.getRideId());

            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error saving payment: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Find payment by ride ID
     */
    public Payment findByRideId(String rideId) {
        String sql = """
            SELECT id, amount, currency, paid_at, ride_id
            FROM payment_record
            WHERE ride_id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, rideId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToPayment(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding payment by ride ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Find payment by payment ID
     */
    public Payment findById(String paymentId) {
        String sql = """
            SELECT id, amount, currency, paid_at, ride_id
            FROM payment_record
            WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, paymentId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToPayment(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding payment by ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Get all payments for a specific user (by their rides)
     */
    public List<Payment> findPaymentsByUserId(String userId) {
        String sql = """
            SELECT p.id, p.amount, p.currency, p.paid_at, p.ride_id
            FROM payment_record p
            JOIN ride r ON p.ride_id = r.id
            WHERE r.rider_id = ? OR r.driver_id = ?
            ORDER BY p.paid_at DESC
        """;

        List<Payment> payments = new ArrayList<>();

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            stmt.setString(2, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                payments.add(mapResultSetToPayment(rs));
            }

        } catch (SQLException e) {
            System.err.println("Error finding payments by user ID: " + e.getMessage());
        }

        return payments;
    }

    /**
     * Check if payment exists for a ride
     */
    public boolean paymentExistsForRide(String rideId) {
        String sql = """
            SELECT 1 FROM payment_record WHERE ride_id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, rideId);
            ResultSet rs = stmt.executeQuery();
            return rs.next();

        } catch (SQLException e) {
            System.err.println("Error checking payment existence: " + e.getMessage());
            return false;
        }
    }

    /**
     * Delete payment record (for testing purposes)
     */
    public boolean delete(String paymentId) {
        String sql = """
            DELETE FROM payment_record WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, paymentId);
            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error deleting payment: " + e.getMessage());
            return false;
        }
    }

    /**
     * Map ResultSet to Payment object
     */
    private Payment mapResultSetToPayment(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        BigDecimal amount = rs.getBigDecimal("amount");
        String currency = rs.getString("currency");
        LocalDateTime paidAt = rs.getTimestamp("paid_at").toLocalDateTime();
        String rideId = rs.getString("ride_id");

        return new Payment(id, amount, currency, paidAt, rideId);
    }
}