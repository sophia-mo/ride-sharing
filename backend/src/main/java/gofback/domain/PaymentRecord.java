package gofback.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Domain model representing a payment record for a completed ride.
 */
public class PaymentRecord {
    private String id;
    private BigDecimal amount;
    private String currency;
    private LocalDateTime paidAt;
    private String rideId;

    public PaymentRecord(BigDecimal amount, String currency, String rideId) {
        this.id = UUID.randomUUID().toString();
        this.amount = amount;
        this.currency = currency != null ? currency : "AUD";
        this.rideId = rideId;
        ZoneId melbourneZone = ZoneId.of("Australia/Melbourne");
        this.paidAt = ZonedDateTime.now(melbourneZone).toLocalDateTime();

        validatePaymentRecord();
    }

    // Constructor for loading from database
    public PaymentRecord(String id, BigDecimal amount, String currency, LocalDateTime paidAt, String rideId) {
        this.id = id;
        this.amount = amount;
        this.currency = currency;
        this.paidAt = paidAt;
        this.rideId = rideId;

        validatePaymentRecord();
    }

    private void validatePaymentRecord() {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Payment record ID cannot be null or empty");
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

    @Override
    public String toString() {
        return String.format("PaymentRecord{id=%s, amount=%s %s, rideId=%s, paidAt=%s}",
                id, currency, amount, rideId, paidAt);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        PaymentRecord that = (PaymentRecord) obj;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
