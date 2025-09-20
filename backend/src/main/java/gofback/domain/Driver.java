package gofback.domain;

/**
 * Rich Domain Object representing a Driver with business behavior.
*/
public class Driver {
    private String userId;
    private String name;
    private String email;
    private String licenseNumber;
    private String vehicleInfo;
    private double rating;

    // Constructor for new driver registration
    public Driver(String userId, String name, String email, String licenseNumber, String vehicleInfo) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.licenseNumber = licenseNumber;
        this.vehicleInfo = vehicleInfo;
        this.rating = 0.0; // New drivers start with no rating

        validateDriver();
    }

    // Constructor for new driver (backward compatibility)
    public Driver(String userId, String licenseNumber, String vehicleInfo) {
        this.userId = userId;
        this.name = "";
        this.email = "";
        this.licenseNumber = licenseNumber;
        this.vehicleInfo = vehicleInfo;
        this.rating = 0.0; // New drivers start with no rating

        validateDriver();
    }

    // Constructor for existing driver (from database)
    public Driver(String userId, String name, String email, String licenseNumber, String vehicleInfo, double rating) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.licenseNumber = licenseNumber;
        this.vehicleInfo = vehicleInfo;
        this.rating = rating;

        validateDriver();
    }

    // Constructor for existing driver (backward compatibility)
    public Driver(String userId, String licenseNumber, String vehicleInfo, double rating) {
        this.userId = userId;
        this.name = "";
        this.email = "";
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
        if (name != null && !name.trim().isEmpty()) {
            // Name validation only if provided
        }
        if (email != null && !email.trim().isEmpty()) {
            if (!isValidEmail(email)) {
                throw new IllegalArgumentException("Invalid email format");
            }
        }
        if (licenseNumber == null || licenseNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("License number cannot be null or empty");
        }
        if (rating < 0.0 || rating > 5.0) {
            throw new IllegalArgumentException("Rating must be between 0.0 and 5.0");
        }
    }

    /**
     * Business logic: Check if email format is valid
     */
    private boolean isValidEmail(String email) {
        return email.contains("@") && email.contains(".");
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

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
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
    public void setName(String name) {
        if (name != null && !name.trim().isEmpty()) {
            this.name = name.trim();
        }
    }

    public void setEmail(String email) {
        if (email != null && !email.trim().isEmpty()) {
            if (!isValidEmail(email)) {
                throw new IllegalArgumentException("Invalid email format");
            }
            this.email = email.trim();
        }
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