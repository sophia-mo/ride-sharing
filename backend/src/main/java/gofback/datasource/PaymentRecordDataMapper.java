package gofback.datasource;

import gofback.domain.PaymentRecord;
import gofback.jdbc.Connector;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;

/**
 * Data Mapper for PaymentRecord entities with transaction support.
 */
public class PaymentRecordDataMapper {

    /**
     * Save payment record using provided connection (for transaction support)
     */
    public boolean save(PaymentRecord record, Connection conn) throws SQLException {
        String sql = """
            INSERT INTO payment_record (id, amount, currency, paid_at, ride_id)
            VALUES (?, ?, ?, ?, ?)
        """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, record.getId());
            stmt.setBigDecimal(2, record.getAmount());
            stmt.setString(3, record.getCurrency());
            stmt.setTimestamp(4, Timestamp.valueOf(record.getPaidAt()));
            stmt.setString(5, record.getRideId());

            int result = stmt.executeUpdate();
            return result > 0;
        }
    }

    /**
     * Find payment record by ride ID
     */
    public PaymentRecord findByRideId(String rideId) {
        String sql = "SELECT * FROM payment_record WHERE ride_id = ?";

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, rideId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToPaymentRecord(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding payment record by ride ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Map ResultSet to PaymentRecord object
     */
    private PaymentRecord mapResultSetToPaymentRecord(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        BigDecimal amount = rs.getBigDecimal("amount");
        String currency = rs.getString("currency");
        LocalDateTime paidAt = rs.getTimestamp("paid_at").toLocalDateTime();
        String rideId = rs.getString("ride_id");

        return new PaymentRecord(id, amount, currency, paidAt, rideId);
    }
}
