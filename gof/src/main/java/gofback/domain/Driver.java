package gofback.domain;

/**
 * Rich Domain Object representing a Driver with business behavior.
 * Part 1B - Domain Model Pattern implementation
 */
public class Driver {
    private String userId;
    private String licenseNumber;
    private String vehicleInfo;
    private double rating;

    // Constructor for new driver
    public Driver(String userId, String licenseNumber, String vehicleInfo) {
        this.userId = userId;
        this.licenseNumber = licenseNumber;
        this.vehicleInfo = vehicleInfo;
        this.rating = 0.0; // New drivers start with no rating
        
        validateDriver();
    }

    // Constructor for existing driver (from database)
    public Driver(String userId, String licenseNumber, String vehicleInfo, double rating) {
        this.userId = userId;
        this.licenseNumber = licenseNumber;
        this.vehicleInfo = vehicleInfo;
        this.rating = rating;
        
        validateDriver();
    }

    /**
     * Business logic: Validate driver data
     */
    private void validateDriver() {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be null or empty");
        }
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
        return userId;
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

    // Setters with validation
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
                           userId, licenseNumber, rating);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Driver driver = (Driver) obj;
        return userId.equals(driver.userId);
    }

    @Override
    public int hashCode() {
        return userId.hashCode();
    }
}