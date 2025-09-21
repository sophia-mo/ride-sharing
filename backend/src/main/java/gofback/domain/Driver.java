package gofback.domain;

/**
 * Rich Domain Object representing a Driver with business behavior.
*/
public class Driver extends User {
    private String licenseNumber;
    private String vehicleInfo;
    private double rating;

    // Constructor for new driver registration
    public Driver(String userId, String name, String email, String password, String licenseNumber, String vehicleInfo) {
        super(userId, name, email, password, "driver");
        this.licenseNumber = licenseNumber;
        this.vehicleInfo = vehicleInfo;
        this.rating = 0.0; // New drivers start with no rating

        validateDriver();
    }

    // Constructor for new driver (backward compatibility)
    public Driver(String userId, String password, String licenseNumber, String vehicleInfo) {
        super(userId, "", "", password, "driver");
        this.licenseNumber = licenseNumber;
        this.vehicleInfo = vehicleInfo;
        this.rating = 0.0; // New drivers start with no rating

        validateDriver();
    }

    // Constructor for existing driver (from database)
    public Driver(String userId, String name, String email, String password, String licenseNumber, String vehicleInfo, double rating) {
        super(userId, name, email, password, "driver");
        this.licenseNumber = licenseNumber;
        this.vehicleInfo = vehicleInfo;
        this.rating = rating;

        validateDriver();
    }

    // Constructor for existing driver (backward compatibility)
    public Driver(String userId, String password, String licenseNumber, String vehicleInfo, double rating) {
        super(userId, "", "", password, "driver");
        this.licenseNumber = licenseNumber;
        this.vehicleInfo = vehicleInfo;
        this.rating = rating;

        validateDriver();
    }

    /**
     * Business logic: Validate driver data
     */
    private void validateDriver() {
        if (licenseNumber == null || licenseNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("License number cannot be null or empty");
        }
        if (rating < 0.0 || rating > 5.0) {
            throw new IllegalArgumentException("Rating must be between 0.0 and 5.0");
        }
    }

    /**
     * Business logic: Check if driver is eligible to accept rides
     */
    public boolean isEligibleForRides() {
        return licenseNumber != null && !licenseNumber.trim().isEmpty() &&
               (rating >= 3.0 || rating == 0.0); // New drivers or good rating
    }

    /**
     * Business logic: Check if driver has good rating
     */
    public boolean hasGoodRating() {
        return rating >= 4.0;
    }

    /**
     * Business logic: Update rating with new feedback
     */
    public void updateRating(double newRating, int totalRides) {
        if (newRating < 0.0 || newRating > 5.0) {
            throw new IllegalArgumentException("Rating must be between 0.0 and 5.0");
        }
        if (totalRides <= 0) {
            throw new IllegalArgumentException("Total rides must be positive");
        }
        
        // Simple average for now (could be more sophisticated)
        this.rating = ((this.rating * (totalRides - 1)) + newRating) / totalRides;
    }

    // Getters
    public String getUserId() {
        return getId();
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public String getVehicleInfo() {
        return vehicleInfo;
    }

    public double getRating() {
        return rating;
    }

    public void setLicenseNumber(String licenseNumber) {
        if (licenseNumber == null || licenseNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("License number cannot be null or empty");
        }
        this.licenseNumber = licenseNumber;
    }

    public void setVehicleInfo(String vehicleInfo) {
        this.vehicleInfo = vehicleInfo;
    }

    @Override
    public String toString() {
        return String.format("Driver{userId=%s, license=%s, rating=%.1f}",
                           getId(), licenseNumber, rating);
    }
}