package gofback.service;

import gofback.datasource.DriverDataMapper;
import gofback.datasource.RiderDataMapper;
import gofback.datasource.RideDataMapper;
import gofback.domain.Rider;
import gofback.domain.Ride;

import java.math.BigDecimal;
import java.util.List;

/**
 * Service layer for Rider business logic coordination.
 * Coordinates between Rider domain models and data access objects.
 *
 * This service handles rider-specific operations and business rules.
 */
public class RiderService {

    private final RiderDataMapper riderDataMapper;
    private final RideDataMapper rideDataMapper;

    public RiderService() {
        this.riderDataMapper = new RiderDataMapper();
        DriverDataMapper driverDataMapper = new DriverDataMapper();
        this.rideDataMapper = new RideDataMapper(this.riderDataMapper, driverDataMapper);
    }

    // Constructor for testing with dependency injection
    public RiderService(RiderDataMapper riderDataMapper, RideDataMapper rideDataMapper) {
        this.riderDataMapper = riderDataMapper;
        this.rideDataMapper = rideDataMapper;
    }

    /**
     * Register a new rider
     */
    public ServiceResult<Rider> registerRider(String riderId, String name, String email) {
        try {
            // Input validation
            if (riderId == null || riderId.trim().isEmpty()) {
                return ServiceResult.failure("Rider ID cannot be empty");
            }
            if (name == null || name.trim().isEmpty()) {
                return ServiceResult.failure("Rider name cannot be empty");
            }
            if (email == null || email.trim().isEmpty()) {
                return ServiceResult.failure("Rider email cannot be empty");
            }

            // Check if rider already exists
            if (riderDataMapper.exists(riderId)) {
                return ServiceResult.failure("Rider with ID " + riderId + " already exists");
            }

            // Check if email is already in use
            Rider existingRider = riderDataMapper.findByEmail(email);
            if (existingRider != null) {
                return ServiceResult.failure("Email " + email + " is already registered");
            }

            // Create rider domain object (includes validation)
            Rider rider = new Rider(riderId, name, email, "default_password");

            // Save to database
            boolean saved = riderDataMapper.save(rider);
            if (saved) {
                return ServiceResult.success(rider, "Rider registered successfully");
            } else {
                return ServiceResult.failure("Failed to register rider");
            }

        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Get rider profile by ID
     */
    public ServiceResult<Rider> getRiderProfile(String riderId) {
        try {
            if (riderId == null || riderId.trim().isEmpty()) {
                return ServiceResult.failure("Rider ID cannot be empty");
            }

            Rider rider = riderDataMapper.findById(riderId);
            if (rider == null) {
                return ServiceResult.failure("Rider not found");
            }

            return ServiceResult.success(rider, "Rider profile retrieved successfully");

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving rider profile: " + e.getMessage());
        }
    }

    /**
     * Update rider profile information
     */
    public ServiceResult<Rider> updateRiderProfile(String riderId, String newName, String newEmail) {
        try {
            if (riderId == null || riderId.trim().isEmpty()) {
                return ServiceResult.failure("Rider ID cannot be empty");
            }

            // Get existing rider
            Rider rider = riderDataMapper.findById(riderId);
            if (rider == null) {
                return ServiceResult.failure("Rider not found");
            }

            // Check if new email is already in use by another rider
            if (newEmail != null && !newEmail.trim().isEmpty() && !newEmail.equals(rider.getEmail())) {
                Rider existingRider = riderDataMapper.findByEmail(newEmail);
                if (existingRider != null && !existingRider.getId().equals(riderId)) {
                    return ServiceResult.failure("Email " + newEmail + " is already registered to another rider");
                }
            }

            // Update rider profile (domain model handles validation)
            rider.updateProfile(newName, newEmail);

            // Update in database
            boolean updated = riderDataMapper.update(rider);
            if (updated) {
                return ServiceResult.success(rider, "Rider profile updated successfully");
            } else {
                return ServiceResult.failure("Failed to update rider profile");
            }

        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Get rider's ride history with enhanced rider information
     */
    public ServiceResult<RiderWithHistory> getRiderWithHistory(String riderId) {
        try {
            if (riderId == null || riderId.trim().isEmpty()) {
                return ServiceResult.failure("Rider ID cannot be empty");
            }

            // Get rider profile
            Rider rider = riderDataMapper.findById(riderId);
            if (rider == null) {
                return ServiceResult.failure("Rider not found");
            }

            // Get rider's ride history
            List<Ride> rides = rideDataMapper.getRidesByRiderId(riderId);
            rider.attachRideHistory(rides);

            // Create enhanced response object
            RiderWithHistory riderWithHistory = new RiderWithHistory(rider, rides);

            return ServiceResult.success(riderWithHistory,
                String.format("Retrieved rider profile with %d rides", rides.size()));

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving rider history: " + e.getMessage());
        }
    }

    /**
     * Get all riders (for admin purposes)
     */
    public ServiceResult<List<Rider>> getAllRiders() {
        try {
            List<Rider> riders = riderDataMapper.getAllRiders();
            return ServiceResult.success(riders, "Retrieved " + riders.size() + " riders");

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving riders: " + e.getMessage());
        }
    }

    /**
     * Get frequent riders (business logic: riders with 10+ rides)
     */
    public ServiceResult<List<Rider>> getFrequentRiders() {
        try {
            List<Rider> riders = riderDataMapper.getRidersByMinimumRides(10);
            return ServiceResult.success(riders, "Retrieved " + riders.size() + " frequent riders");

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving frequent riders: " + e.getMessage());
        }
    }


    /**
     * Get top spending riders
     */
    public ServiceResult<List<Rider>> getTopSpendingRiders(int limit) {
        try {
            if (limit <= 0) {
                return ServiceResult.failure("Limit must be positive");
            }

            List<Rider> riders = riderDataMapper.getTopSpendingRiders(limit);
            return ServiceResult.success(riders,
                String.format("Retrieved top %d spending riders", riders.size()));

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving top spending riders: " + e.getMessage());
        }
    }

    /**
     * Process completed ride for rider (update statistics)
     * This method should be called when a ride is completed
     */
    public ServiceResult<Rider> processCompletedRide(String riderId, BigDecimal ridefare) {
        try {
            if (riderId == null || riderId.trim().isEmpty()) {
                return ServiceResult.failure("Rider ID cannot be empty");
            }
            if (ridefare == null || ridefare.compareTo(BigDecimal.ZERO) <= 0) {
                return ServiceResult.failure("Ride fare must be positive");
            }

            // Get rider
            Rider rider = riderDataMapper.findById(riderId);
            if (rider == null) {
                return ServiceResult.failure("Rider not found");
            }

            // Update rider statistics (domain model handles business logic)
            rider.recordCompletedRide(ridefare);
            return ServiceResult.success(rider, "Rider statistics updated after completed ride");

        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Error processing completed ride: " + e.getMessage());
        }
    }

    /**
     * Validate rider eligibility for ride requests
     */
    public ServiceResult<Boolean> validateRiderEligibility(String riderId) {
        try {
            if (riderId == null || riderId.trim().isEmpty()) {
                return ServiceResult.failure("Rider ID cannot be empty");
            }

            Rider rider = riderDataMapper.findById(riderId);
            if (rider == null) {
                return ServiceResult.failure("Rider not found");
            }

            // Basic eligibility check - rider exists and has valid data
            boolean eligible = rider.getTotalRidesCount() >= 0;
            String message = eligible ? "Rider is eligible to request rides" : "Rider is not eligible to request rides";

            return ServiceResult.success(eligible, message);

        } catch (Exception e) {
            return ServiceResult.failure("Error validating rider eligibility: " + e.getMessage());
        }
    }

    /**
     * Inner class for enhanced rider response with history
     */
    public static class RiderWithHistory {
        private final Rider rider;
        private final List<Ride> rideHistory;

        public RiderWithHistory(Rider rider, List<Ride> rideHistory) {
            this.rider = rider;
            this.rideHistory = rideHistory;
        }

        public Rider getRider() {
            return rider;
        }

        public List<Ride> getRideHistory() {
            return rideHistory;
        }

        public int getTotalRides() {
            return rideHistory.size();
        }

        public BigDecimal getTotalSpentFromHistory() {
            return rideHistory.stream()
                .filter(ride -> "COMPLETED".equals(ride.getStatus().name()))
                .map(Ride::getFareEstimate)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }
}
