package gofback.service;

import gofback.datasource.RideDAO;
import gofback.domain.*;
import gofback.jdbc.Connector;
import gofback.service.DriverAvailabilityService;
import gofback.service.ServiceResult;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service layer for Ride business logic coordination.
 * Coordinates between domain models and data access objects.
 */
public class RideService {

    private final RideDAO rideDAO;
    private final DriverAvailabilityService availabilityService;
    private final FareCalculator fareCalculator;

    public RideService() {
        this.rideDAO = new RideDAO();
        this.availabilityService = new DriverAvailabilityService();
        this.fareCalculator = new FareCalculator();
    }

    // Constructor for testing with dependency injection
    public RideService(RideDAO rideDAO, DriverAvailabilityService availabilityService, FareCalculator fareCalculator) {
        this.rideDAO = rideDAO;
        this.availabilityService = availabilityService;
        this.fareCalculator = fareCalculator;
    }

    /**
     * Request a new ride (Requirement 8: Request Ride - Rider)
     * Business rules:
     * - Calculate fare based on pickup and destination
     * - Validate postcode formats
     * - Create ride with REQUESTED status
     */
    public ServiceResult<Ride> requestRide(String riderId, String pickupPostcode, String destinationPostcode) {
        try {
            // Input validation
            if (riderId == null || riderId.trim().isEmpty()) {
                return ServiceResult.failure("Rider ID cannot be empty");
            }
            if (pickupPostcode == null || destinationPostcode == null) {
                return ServiceResult.failure("Pickup and destination postcodes are required");
            }

            // Validate postcode format (4-digit numbers)
            if (!isValidPostcode(pickupPostcode)) {
                return ServiceResult.failure("Invalid pickup postcode format. Must be 4 digits.");
            }
            if (!isValidPostcode(destinationPostcode)) {
                return ServiceResult.failure("Invalid destination postcode format. Must be 4 digits.");
            }

            // Ensure postcodes exist in database
            if (!ensurePostcodeExists(pickupPostcode) || !ensurePostcodeExists(destinationPostcode)) {
                return ServiceResult.failure("Failed to process postcodes");
            }

            // Calculate fare using business rules
            BigDecimal fareEstimate = fareCalculator.calculateFare(pickupPostcode, destinationPostcode);

            // Create ride domain object (includes validation)
            Ride ride = new Ride(riderId, pickupPostcode, destinationPostcode, fareEstimate);

            // Save to database
            boolean saved = rideDAO.save(ride);
            if (saved) {
                return ServiceResult.success(ride, "Ride requested successfully");
            } else {
                return ServiceResult.failure("Failed to save ride request");
            }

        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Request a scheduled ride (Enhanced version with custom time)
     * Business rules:
     * - Calculate fare based on pickup and destination
     * - Validate postcode formats
     * - Validate scheduled time (must be future, within limits)
     * - Create ride with REQUESTED status and scheduled time
     */
    public ServiceResult<Ride> requestRide(String riderId, String pickupPostcode, String destinationPostcode, LocalDateTime scheduledTime) {
        try {
            // Input validation
            if (riderId == null || riderId.trim().isEmpty()) {
                return ServiceResult.failure("Rider ID cannot be empty");
            }
            if (pickupPostcode == null || destinationPostcode == null) {
                return ServiceResult.failure("Pickup and destination postcodes are required");
            }
            if (scheduledTime == null) {
                return ServiceResult.failure("Scheduled time cannot be null");
            }

            // Validate postcode format (4-digit numbers)
            if (!isValidPostcode(pickupPostcode)) {
                return ServiceResult.failure("Invalid pickup postcode format. Must be 4 digits.");
            }
            if (!isValidPostcode(destinationPostcode)) {
                return ServiceResult.failure("Invalid destination postcode format. Must be 4 digits.");
            }

            // Ensure postcodes exist in database
            if (!ensurePostcodeExists(pickupPostcode) || !ensurePostcodeExists(destinationPostcode)) {
                return ServiceResult.failure("Failed to process postcodes");
            }

            // Calculate fare using business rules
            BigDecimal fareEstimate = fareCalculator.calculateFare(pickupPostcode, destinationPostcode);

            // Create scheduled ride domain object (includes validation for scheduled time)
            Ride ride = new Ride(riderId, pickupPostcode, destinationPostcode, fareEstimate, scheduledTime);

            // Save to database
            boolean saved = rideDAO.save(ride);
            if (saved) {
                return ServiceResult.success(ride, "Scheduled ride requested successfully");
            } else {
                return ServiceResult.failure("Failed to save scheduled ride request");
            }

        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Get available rides for a driver (Requirement 4: View Rides - Driver)
     * Business rules:
     * - Only show REQUESTED rides
     * - Filter based on driver's availability schedule
     * - If no availability configured, show all rides
     */
    public ServiceResult<List<Ride>> getAvailableRidesForDriver(String driverId) {
        try {
            if (driverId == null || driverId.trim().isEmpty()) {
                return ServiceResult.failure("Driver ID cannot be empty");
            }

            // Get driver's availability schedule
            ServiceResult<List<DriverAvailability>> availabilityResult =
                availabilityService.getDriverAvailabilities(driverId);

            if (!availabilityResult.isSuccess()) {
                return ServiceResult.failure("Error retrieving driver availability: " + availabilityResult.getMessage());
            }

            List<DriverAvailability> availabilities = availabilityResult.getData();

            // Get all requested rides
            List<Ride> requestedRides = rideDAO.getAvailableRides();

            // Filter rides based on driver availability and business rules
            List<Ride> availableRides = requestedRides.stream()
                .filter(ride -> ride.canBeAcceptedBy(driverId, availabilities))
                .collect(Collectors.toList());

            String message = String.format("Found %d available rides", availableRides.size());
            if (availabilities.isEmpty()) {
                message += " (no availability restrictions)";
            } else {
                message += " (within availability window)";
            }

            return ServiceResult.success(availableRides, message);

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving available rides: " + e.getMessage());
        }
    }

    /**
     * Accept a ride (Requirement 5: Accept Ride - Driver)
     * Business rules:
     * - Ride must be in REQUESTED status
     * - Driver must be within availability window (if configured)
     * - Update ride status to ACCEPTED and assign driver
     */
    public ServiceResult<Ride> acceptRide(String rideId, String driverId) {
        try {
            if (rideId == null || rideId.trim().isEmpty()) {
                return ServiceResult.failure("Ride ID cannot be empty");
            }
            if (driverId == null || driverId.trim().isEmpty()) {
                return ServiceResult.failure("Driver ID cannot be empty");
            }

            // Get the ride
            Ride ride = rideDAO.findById(rideId);
            if (ride == null) {
                return ServiceResult.failure("Ride not found");
            }

            // Get driver's availability for validation
            ServiceResult<List<DriverAvailability>> availabilityResult =
                availabilityService.getDriverAvailabilities(driverId);

            if (!availabilityResult.isSuccess()) {
                return ServiceResult.failure("Error retrieving driver availability: " + availabilityResult.getMessage());
            }

            List<DriverAvailability> availabilities = availabilityResult.getData();

            // Business logic validation through domain model
            if (!ride.canBeAcceptedBy(driverId, availabilities)) {
                if (!availabilities.isEmpty() && !ride.isWithinAvailabilityWindow(availabilities)) {
                    return ServiceResult.failure("Ride is outside your availability window");
                } else {
                    return ServiceResult.failure("Ride cannot be accepted");
                }
            }

            // Accept the ride (domain model handles status transition validation)
            ride.acceptRide(driverId);

            // Update in database
            boolean updated = rideDAO.update(ride);
            if (updated) {
                return ServiceResult.success(ride, "Ride accepted successfully");
            } else {
                return ServiceResult.failure("Failed to update ride status");
            }

        } catch (IllegalStateException e) {
            return ServiceResult.failure("Cannot accept ride: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Update ride status (for driver workflow: ACCEPTED -> ENROUTE -> COMPLETED)
     */
    public ServiceResult<Ride> updateRideStatus(String rideId, String newStatusString) {
        try {
            if (rideId == null || rideId.trim().isEmpty()) {
                return ServiceResult.failure("Ride ID cannot be empty");
            }

            // Parse new status
            RideStatus newStatus;
            try {
                newStatus = RideStatus.fromString(newStatusString);
            } catch (IllegalArgumentException e) {
                return ServiceResult.failure("Invalid status: " + newStatusString);
            }

            // Get the ride
            Ride ride = rideDAO.findById(rideId);
            if (ride == null) {
                return ServiceResult.failure("Ride not found");
            }

            // Update status (domain model handles validation)
            ride.updateStatus(newStatus);

            // Update in database
            boolean updated = rideDAO.update(ride);
            if (updated) {
                return ServiceResult.success(ride, "Ride status updated to " + newStatus.getDisplayName());
            } else {
                return ServiceResult.failure("Failed to update ride status");
            }

        } catch (IllegalStateException e) {
            return ServiceResult.failure("Invalid status transition: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Cancel a ride (for riders)
     */
    public ServiceResult<Ride> cancelRide(String rideId) {
        try {
            if (rideId == null || rideId.trim().isEmpty()) {
                return ServiceResult.failure("Ride ID cannot be empty");
            }

            // Get the ride
            Ride ride = rideDAO.findById(rideId);
            if (ride == null) {
                return ServiceResult.failure("Ride not found");
            }

            // Cancel the ride (domain model handles validation)
            ride.cancelRide();

            // Update in database
            boolean updated = rideDAO.update(ride);
            if (updated) {
                return ServiceResult.success(ride, "Ride cancelled successfully");
            } else {
                return ServiceResult.failure("Failed to cancel ride");
            }

        } catch (IllegalStateException e) {
            return ServiceResult.failure("Cannot cancel ride: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Get ride history for a rider
     */
    public ServiceResult<List<Ride>> getRideHistoryForRider(String riderId) {
        try {
            if (riderId == null || riderId.trim().isEmpty()) {
                return ServiceResult.failure("Rider ID cannot be empty");
            }

            List<Ride> rides = rideDAO.getRidesByRiderId(riderId);
            return ServiceResult.success(rides, "Retrieved " + rides.size() + " rides");

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving ride history: " + e.getMessage());
        }
    }

    /**
     * Get ride history for a driver
     */
    public ServiceResult<List<Ride>> getRideHistoryForDriver(String driverId) {
        try {
            if (driverId == null || driverId.trim().isEmpty()) {
                return ServiceResult.failure("Driver ID cannot be empty");
            }

            List<Ride> rides = rideDAO.getRidesByDriverId(driverId);
            return ServiceResult.success(rides, "Retrieved " + rides.size() + " rides");

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving ride history: " + e.getMessage());
        }
    }

    /**
     * Get fare estimate for a potential ride
     */
    public ServiceResult<BigDecimal> getFareEstimate(String pickupPostcode, String destinationPostcode) {
        try {
            BigDecimal fare = fareCalculator.calculateFare(pickupPostcode, destinationPostcode);
            String zoneDescription = fareCalculator.getFareZoneDescription(pickupPostcode, destinationPostcode);

            return ServiceResult.success(fare, zoneDescription);

        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Error calculating fare: " + e.getMessage());
        }
    }

    /**
     * Get ride by ID (utility method)
     */
    public ServiceResult<Ride> getRideById(String rideId) {
        try {
            if (rideId == null || rideId.trim().isEmpty()) {
                return ServiceResult.failure("Ride ID cannot be empty");
            }

            Ride ride = rideDAO.findById(rideId);
            if (ride == null) {
                return ServiceResult.failure("Ride not found");
            }

            return ServiceResult.success(ride, "Ride retrieved successfully");

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving ride: " + e.getMessage());
        }
    }

    /**
     * Check if driver is currently available to accept rides
     */
    public ServiceResult<Boolean> isDriverAvailable(String driverId) {
        try {
            ServiceResult<List<DriverAvailability>> availabilityResult =
                availabilityService.getDriverAvailabilities(driverId);

            if (!availabilityResult.isSuccess()) {
                return ServiceResult.failure("Error checking driver availability: " + availabilityResult.getMessage());
            }

            List<DriverAvailability> availabilities = availabilityResult.getData();

            // If no availability configured, driver is always available
            if (availabilities.isEmpty()) {
                return ServiceResult.success(true, "Driver has no availability restrictions");
            }

            // Check if current time falls within any availability window (Melbourne timezone)
            ZoneId melbourneZone = ZoneId.of("Australia/Melbourne");
            java.time.LocalDateTime now = ZonedDateTime.now(melbourneZone).toLocalDateTime();
            DayOfWeek currentDay = DayOfWeek.valueOf(now.getDayOfWeek().name());
            String currentTime = now.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));

            boolean available = availabilities.stream()
                .anyMatch(availability -> availability.isAvailableAt(currentDay, currentTime));

            String message = available ? "Driver is currently available" : "Driver is outside availability window";
            return ServiceResult.success(available, message);

        } catch (Exception e) {
            return ServiceResult.failure("Error checking driver availability: " + e.getMessage());
        }
    }

    /**
     * Validate postcode format - must be exactly 4 digits
     */
    private boolean isValidPostcode(String postcode) {
        if (postcode == null || postcode.trim().isEmpty()) {
            return false;
        }

        String trimmed = postcode.trim();
        if (trimmed.length() != 4) {
            return false;
        }

        try {
            Integer.parseInt(trimmed);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Ensure postcode exists in database, create if it doesn't exist
     */
    private boolean ensurePostcodeExists(String postcode) {
        try (Connection conn = Connector.getConnection()) {
            // Check if postcode already exists
            String checkSql = "SELECT code FROM postcode WHERE code = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setString(1, postcode);
                ResultSet rs = checkStmt.executeQuery();
                if (rs.next()) {
                    return true; // Already exists
                }
            }

            // Create new postcode with appropriate area description
            String area = generateAreaDescription(postcode);
            String insertSql = "INSERT INTO postcode (code, area) VALUES (?, ?) ON CONFLICT (code) DO NOTHING";
            try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                insertStmt.setString(1, postcode);
                insertStmt.setString(2, area);
                insertStmt.executeUpdate();
                return true;
            }

        } catch (Exception e) {
            System.err.println("Error ensuring postcode exists: " + e.getMessage());
            return false;
        }
    }

    /**
     * Generate area description based on postcode according to fare rules
     */
    private String generateAreaDescription(String postcode) {
        int code = Integer.parseInt(postcode);

        // Airport
        if (code == 3045) {
            return "Melbourne Airport";
        }

        // Interstate (non-3xxx)
        if (code < 3000 || code > 3999) {
            return getStateFromPostcode(postcode) + " (Interstate)";
        }

        // Regional Victoria (3xxx but not Metro Melbourne 3000-3299)
        if (code >= 3300 && code <= 3999) {
            return "Regional Victoria";
        }

        // Metro Melbourne (3000-3299)
        return "Metro Melbourne";
    }

    /**
     * Get state name from postcode first digit
     */
    private String getStateFromPostcode(String postcode) {
        char firstDigit = postcode.charAt(0);
        switch (firstDigit) {
            case '1': case '2': return "NSW";
            case '3': return "VIC";
            case '4': return "QLD";
            case '5': return "SA";
            case '6': case '9': return "WA";
            case '7': return "TAS";
            case '8': return "SA/NT";
            case '0': return "ACT/NT";
            default: return "Unknown";
        }
    }
}