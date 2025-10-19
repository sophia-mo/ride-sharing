package gofback.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Domain model representing a payment record for a completed ride.
 * This class encapsulates payment information and business logic.
 */
public class Payment {
    private String id;
    private BigDecimal amount;
    private String currency;
    private LocalDateTime paidAt;
    private String rideId;

    /**
     * Constructor for creating a new payment record
     */
    public Payment(BigDecimal amount, String currency, String rideId) {
        this.id = UUID.randomUUID().toString();
        this.amount = amount;
        this.currency = currency != null ? currency : "AUD";
        // Use Melbourne/Australia timezone
        ZoneId melbourneZone = ZoneId.of("Australia/Melbourne");
        this.paidAt = ZonedDateTime.now(melbourneZone).toLocalDateTime();
        this.rideId = rideId;

        validatePayment();
    }

    /**
     * Constructor for existing payment records (from database)
     */
    public Payment(String id, BigDecimal amount, String currency, LocalDateTime paidAt, String rideId) {
        this.id = id;
        this.amount = amount;
        this.currency = currency;
        this.paidAt = paidAt;
        this.rideId = rideId;

        validatePayment();
    }

    /**
     * Business logic: Validate payment data
     */
    private void validatePayment() {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Payment ID cannot be null or empty");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive");
        }
        if (currency == null || currency.trim().isEmpty()) {
            throw new IllegalArgumentException("Currency cannot be null or empty");
        }
        if (paidAt == null) {
            throw new IllegalArgumentException("Payment time cannot be null");
        }
        if (rideId == null || rideId.trim().isEmpty()) {
            throw new IllegalArgumentException("Ride ID cannot be null or empty");
        }
    }

    // Getters
    public String getId() {
        return id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public String getRideId() {
        return rideId;
    }

    // Formatted getters for display
    public String getFormattedAmount() {
        return String.format("%s %.2f", currency, amount);
    }

    public String getFormattedPaidAt() {
        return paidAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    @Override
    public String toString() {
        return String.format("Payment{id=%s, amount=%s, rideId=%s, paidAt=%s}",
                           id, getFormattedAmount(), rideId, getFormattedPaidAt());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Payment payment = (Payment) obj;
        return id.equals(payment.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}