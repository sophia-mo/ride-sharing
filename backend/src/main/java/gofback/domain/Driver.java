package gofback.domain;

/**
 * Rich Domain Object representing a Driver with business behavior.
*/
public class Driver extends User {

    // Constructor for new driver registration
    public Driver(String userId, String name, String email, String password) {
        super(userId, name, email, password, "driver");
        validateDriver();
    }

    /**
     * Business logic: Validate driver data
     */
    private void validateDriver() {
        // Basic validation - Driver extends User, so User validation is already done
        // No additional driver-specific fields to validate since they're not in schema
    }

    /**
     * Business logic: Check if driver is eligible to accept rides
     */
    public boolean isEligibleForRides() {
        // Driver is eligible if they exist and have valid user data
        return getId() != null && !getId().trim().isEmpty();
    }

    // Getters
    public String getUserId() {
        return getId();
    }

    @Override
    public String toString() {
        return String.format("Driver{userId=%s, name=%s, email=%s}",
                           getId(), getName(), getEmail());
    }
}