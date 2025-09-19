package gofback.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Rich Domain Object representing a Rider (User who requests rides).
 * Implements Domain Model Pattern with encapsulated business logic.
 *
 * A Rider is a specialized type of User who can request rides.
 * This class contains rider-specific business rules and behaviors.
 */
public class Rider {
    private String id;                  // Identity Field (same as app_user.id)
    private String name;                // From app_user table
    private String email;               // From app_user table
    private LocalDateTime registeredAt; // When rider joined

    // Rider-specific attributes
    private int totalRidesCount;        // Calculated field
    private BigDecimal totalSpent;      // Calculated field
    private String preferredPaymentMethod; // Future enhancement
    private boolean isActive;           // Status flag

    /**
     * Constructor for new rider registration
     */
    public Rider(String id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.registeredAt = LocalDateTime.now();
        this.totalRidesCount = 0;
        this.totalSpent = BigDecimal.ZERO;
        this.isActive = true;

        validateRider();
    }

    /**
     * Constructor for existing rider (from database)
     */
    public Rider(String id, String name, String email, LocalDateTime registeredAt,
                 int totalRidesCount, BigDecimal totalSpent, boolean isActive) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.registeredAt = registeredAt;
        this.totalRidesCount = totalRidesCount;
        this.totalSpent = totalSpent != null ? totalSpent : BigDecimal.ZERO;
        this.isActive = isActive;

        validateRider();
    }

    /**
     * Business logic: Validate rider data
     */
    private void validateRider() {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Rider ID cannot be null or empty");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Rider name cannot be null or empty");
        }
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Rider email cannot be null or empty");
        }
        if (!isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email format");
        }
        if (totalRidesCount < 0) {
            throw new IllegalArgumentException("Total rides count cannot be negative");
        }
        if (totalSpent != null && totalSpent.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Total spent cannot be negative");
        }
    }

    /**
     * Business logic: Check if email format is valid
     */
    private boolean isValidEmail(String email) {
        return email.contains("@") && email.contains(".");
    }

    /**
     * Business logic: Check if rider is eligible to request rides
     */
    public boolean canRequestRides() {
        return isActive && (totalRidesCount >= 0); // Basic eligibility check
    }

    /**
     * Business logic: Update statistics after a ride is completed
     */
    public void recordCompletedRide(BigDecimal ridefare) {
        if (ridefare == null || ridefare.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Ride fare must be positive");
        }

        this.totalRidesCount += 1;
        this.totalSpent = this.totalSpent.add(ridefare);
    }

    /**
     * Business logic: Check if rider is a frequent customer (business rule)
     */
    public boolean isFrequentRider() {
        return totalRidesCount >= 10; // Business rule: 10+ rides = frequent
    }

    /**
     * Business logic: Check if rider is a premium customer (business rule)
     */
    public boolean isPremiumRider() {
        return totalSpent.compareTo(new BigDecimal("500.00")) >= 0; // $500+ spent = premium
    }

    /**
     * Business logic: Get rider's discount rate based on status
     */
    public BigDecimal getDiscountRate() {
        if (isPremiumRider()) {
            return new BigDecimal("0.10"); // 10% discount for premium
        } else if (isFrequentRider()) {
            return new BigDecimal("0.05"); // 5% discount for frequent
        }
        return BigDecimal.ZERO; // No discount
    }

    /**
     * Business logic: Deactivate rider account
     */
    public void deactivateAccount() {
        this.isActive = false;
    }

    /**
     * Business logic: Reactivate rider account
     */
    public void reactivateAccount() {
        this.isActive = true;
    }

    /**
     * Business logic: Update rider profile information
     */
    public void updateProfile(String newName, String newEmail) {
        if (newName != null && !newName.trim().isEmpty()) {
            this.name = newName.trim();
        }
        if (newEmail != null && !newEmail.trim().isEmpty() && isValidEmail(newEmail)) {
            this.email = newEmail.trim();
        }

        validateRider(); // Re-validate after updates
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public int getTotalRidesCount() {
        return totalRidesCount;
    }

    public BigDecimal getTotalSpent() {
        return totalSpent;
    }

    public String getPreferredPaymentMethod() {
        return preferredPaymentMethod;
    }

    public boolean isActive() {
        return isActive;
    }

    // Formatted getters for display
    public String getFormattedTotalSpent() {
        return String.format("$%.2f", totalSpent);
    }

    public String getRiderStatus() {
        if (isPremiumRider()) return "Premium";
        if (isFrequentRider()) return "Frequent";
        return "Regular";
    }

    @Override
    public String toString() {
        return String.format("Rider{id=%s, name=%s, email=%s, rides=%d, spent=%s, status=%s}",
                           id, name, email, totalRidesCount, getFormattedTotalSpent(), getRiderStatus());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Rider rider = (Rider) obj;
        return id.equals(rider.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}