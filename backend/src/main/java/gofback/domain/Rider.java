package gofback.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Rich Domain Object representing a Rider (User who requests rides).
 * Implements Domain Model Pattern with encapsulated business logic.
 *
 * A Rider is a specialized type of User who can request rides.
 * This class contains rider-specific business rules and behaviors.
 */
public class Rider extends User {
    // Rider-specific attributes
    private int totalRidesCount;        // Calculated field
    private BigDecimal totalSpent;      // Calculated field
    private List<Ride> rideHistory;     // 1-to-many association back to rides

    /**
     * Constructor for new rider registration
     */
    public Rider(String id, String name, String email, String password) {
        super(id, name, email, password, "rider");
        this.totalRidesCount = 0;
        this.totalSpent = BigDecimal.ZERO;
        this.rideHistory = new ArrayList<>();

        validateRider();
    }

    /**
     * Constructor for existing rider (from database)
     */
    public Rider(String id, String name, String email, String password, int totalRidesCount, BigDecimal totalSpent) {
        super(id, name, email, password, "rider");
        this.totalRidesCount = totalRidesCount;
        this.totalSpent = totalSpent != null ? totalSpent : BigDecimal.ZERO;
        this.rideHistory = new ArrayList<>();

        validateRider();
    }

    /**
     * Business logic: Validate rider data
     */
    private void validateRider() {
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
     * Business logic: Update rider profile information
     */
    public void updateProfile(String newName, String newEmail) {
        if (newName != null && !newName.trim().isEmpty()) {
            // Name is now inherited from User, can't directly set
        }
        if (newEmail != null && !newEmail.trim().isEmpty() && isValidEmail(newEmail)) {
            // Email is now inherited from User, can't directly set
        }

        validateRider(); // Re-validate after updates
    }

    public void attachRideHistory(List<Ride> rides) {
        this.rideHistory = rides != null ? new ArrayList<>(rides) : new ArrayList<>();
    }

    public void addRide(Ride ride) {
        if (ride == null) {
            throw new IllegalArgumentException("Ride cannot be null");
        }
        if (!ride.getRiderId().equals(getId())) {
            throw new IllegalArgumentException("Ride does not belong to this rider");
        }
        this.rideHistory.add(ride);
    }

    public List<Ride> getRideHistory() {
        return Collections.unmodifiableList(rideHistory);
    }


    public int getTotalRidesCount() {
        return totalRidesCount;
    }

    public BigDecimal getTotalSpent() {
        return totalSpent;
    }



    // Formatted getters for display
    public String getFormattedTotalSpent() {
        return String.format("$%.2f", totalSpent);
    }

    public String getRiderStatus() {
        if (totalRidesCount >= 10) return "Frequent";
        return "Regular";
    }

    @Override
    public String toString() {
        return String.format("Rider{id=%s, name=%s, email=%s, rides=%d, spent=%s, status=%s}",
                           getId(), getName(), getEmail(), totalRidesCount, getFormattedTotalSpent(), getRiderStatus());
    }
}
