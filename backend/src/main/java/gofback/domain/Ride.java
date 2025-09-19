package gofback.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * Rich Domain Object representing a ride with business behavior.
 * Implements Domain Model Pattern with encapsulated business logic.
 */
public class Ride {
    private String id;                      // Identity Field (UUID)
    private String pickupPostcode;          // 4-digit postcode
    private String destinationPostcode;     // 4-digit postcode
    private BigDecimal fareEstimate;        // Calculated fare
    private LocalDateTime requestedAt;      // When ride was requested
    private RideStatus status;              // Current status
    private String riderId;                 // Foreign Key to Rider
    private String driverId;                // Foreign Key to Driver (nullable)

    // Constructor for immediate rides (current time)
    public Ride(String riderId, String pickupPostcode, String destinationPostcode, BigDecimal fareEstimate) {
        this.id = UUID.randomUUID().toString();
        this.riderId = riderId;
        this.pickupPostcode = pickupPostcode;
        this.destinationPostcode = destinationPostcode;
        this.fareEstimate = fareEstimate;
        // Use Melbourne/Australia timezone for ride creation
        ZoneId melbourneZone = ZoneId.of("Australia/Melbourne");
        this.requestedAt = ZonedDateTime.now(melbourneZone).toLocalDateTime();
        this.status = RideStatus.REQUESTED;
        this.driverId = null;

        validateRide();
    }

    // Constructor for scheduled rides (custom time)
    public Ride(String riderId, String pickupPostcode, String destinationPostcode,
                BigDecimal fareEstimate, LocalDateTime scheduledTime) {
        this.id = UUID.randomUUID().toString();
        this.riderId = riderId;
        this.pickupPostcode = pickupPostcode;
        this.destinationPostcode = destinationPostcode;
        this.fareEstimate = fareEstimate;
        this.requestedAt = scheduledTime;
        this.status = RideStatus.REQUESTED;
        this.driverId = null;

        validateRide();
        validateScheduledTime();
    }

    // Constructor for existing rides (from database)
    public Ride(String id, String riderId, String pickupPostcode, String destinationPostcode,
                BigDecimal fareEstimate, LocalDateTime requestedAt, RideStatus status, String driverId) {
        this.id = id;
        this.riderId = riderId;
        this.pickupPostcode = pickupPostcode;
        this.destinationPostcode = destinationPostcode;
        this.fareEstimate = fareEstimate;
        this.requestedAt = requestedAt;
        this.status = status;
        this.driverId = driverId;

        validateRide();
    }

    /**
     * Business logic: Validate ride data
     */
    private void validateRide() {
        if (riderId == null || riderId.trim().isEmpty()) {
            throw new IllegalArgumentException("Rider ID cannot be null or empty");
        }
        if (pickupPostcode == null || !pickupPostcode.matches("\\d{4}")) {
            throw new IllegalArgumentException("Invalid pickup postcode format");
        }
        if (destinationPostcode == null || !destinationPostcode.matches("\\d{4}")) {
            throw new IllegalArgumentException("Invalid destination postcode format");
        }
        if (fareEstimate == null || fareEstimate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Fare estimate must be positive");
        }
        if (requestedAt == null) {
            throw new IllegalArgumentException("Requested time cannot be null");
        }
        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }
    }

    /**
     * Validate scheduled time for future rides
     */
    private void validateScheduledTime() {
        ZoneId melbourneZone = ZoneId.of("Australia/Melbourne");
        LocalDateTime now = ZonedDateTime.now(melbourneZone).toLocalDateTime();

        // Check if scheduled time is in the past
        if (requestedAt.isBefore(now.minusMinutes(5))) { // Allow 5-minute buffer for processing time
            throw new IllegalArgumentException("Scheduled time cannot be in the past");
        }

        // Check if scheduled time is too far in the future (30 days max)
        LocalDateTime maxFutureTime = now.plusDays(30);
        if (requestedAt.isAfter(maxFutureTime)) {
            throw new IllegalArgumentException("Cannot schedule rides more than 30 days in advance");
        }

        // No time restrictions - drivers can set their own availability windows
        // Any time of day (0:00-23:59) is allowed for scheduling
    }

    /**
     * Business logic: Check if this ride can be accepted by a driver
     * considering their availability schedule
     */
    public boolean canBeAcceptedBy(String driverId, List<DriverAvailability> driverAvailabilities) {
        // Can only accept REQUESTED rides
        if (this.status != RideStatus.REQUESTED) {
            return false;
        }

        // Driver cannot accept their own ride (if they were somehow a rider too)
        if (this.riderId.equals(driverId)) {
            return false;
        }

        // If driver has no availability configured, they can accept anytime
        if (driverAvailabilities == null || driverAvailabilities.isEmpty()) {
            return true;
        }

        // Check if ride request time falls within driver's availability window
        return isWithinAvailabilityWindow(driverAvailabilities);
    }

    /**
     * Business logic: Check if ride request time is within driver's availability
     */
    public boolean isWithinAvailabilityWindow(List<DriverAvailability> availabilities) {
        if (availabilities == null || availabilities.isEmpty()) {
            return true; // No restrictions if no availability set
        }

        DayOfWeek requestDay = getDayOfWeekFromRequestTime();
        String requestTime = getTimeFromRequestTime();

        return availabilities.stream()
            .anyMatch(availability -> availability.isAvailableAt(requestDay, requestTime));
    }

    /**
     * Business logic: Accept this ride by a driver
     */
    public void acceptRide(String driverId) {
        if (driverId == null || driverId.trim().isEmpty()) {
            throw new IllegalArgumentException("Driver ID cannot be null or empty");
        }

        // Validate state transition
        status.validateTransition(RideStatus.ACCEPTED);

        this.driverId = driverId;
        this.status = RideStatus.ACCEPTED;
    }

    /**
     * Business logic: Update ride status with validation
     */
    public void updateStatus(RideStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("New status cannot be null");
        }

        // Validate transition is allowed
        status.validateTransition(newStatus);

        this.status = newStatus;
    }

    /**
     * Business logic: Check if ride can be cancelled
     */
    public boolean canBeCancelled() {
        return status == RideStatus.REQUESTED;
    }

    /**
     * Business logic: Cancel the ride
     */
    public void cancelRide() {
        if (!canBeCancelled()) {
            throw new IllegalStateException("Ride cannot be cancelled in current status: " + status);
        }
        this.status = RideStatus.CANCELLED;
    }

    /**
     * Business logic: Check if ride is available for drivers to see
     */
    public boolean isAvailableForDrivers() {
        return status == RideStatus.REQUESTED;
    }

    /**
     * Business logic: Get estimated duration (simplified - could be more complex)
     */
    public int getEstimatedDurationMinutes() {
        // Simple business rule based on fare
        if (fareEstimate.compareTo(new BigDecimal("500")) >= 0) {
            return 300; // Interstate: 5 hours
        } else if (fareEstimate.compareTo(new BigDecimal("220")) >= 0) {
            return 180; // Regional: 3 hours
        } else if (fareEstimate.compareTo(new BigDecimal("60")) >= 0) {
            return 45;  // Airport: 45 minutes
        } else {
            return 30;  // Metro: 30 minutes
        }
    }

    /**
     * Helper method to extract day of week from request time
     */
    private DayOfWeek getDayOfWeekFromRequestTime() {
        java.time.DayOfWeek javaDayOfWeek = requestedAt.getDayOfWeek();
        return DayOfWeek.valueOf(javaDayOfWeek.name());
    }

    /**
     * Helper method to extract time from request time
     */
    private String getTimeFromRequestTime() {
        return requestedAt.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getPickupPostcode() {
        return pickupPostcode;
    }

    public String getDestinationPostcode() {
        return destinationPostcode;
    }

    public BigDecimal getFareEstimate() {
        return fareEstimate;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public RideStatus getStatus() {
        return status;
    }

    public String getRiderId() {
        return riderId;
    }

    public String getDriverId() {
        return driverId;
    }

    // Formatted getters for display
    public String getFormattedRequestTime() {
        return requestedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    public String getFormattedFare() {
        return String.format("$%.2f", fareEstimate);
    }

    @Override
    public String toString() {
        return String.format("Ride{id=%s, from=%s, to=%s, fare=%s, status=%s}",
                           id, pickupPostcode, destinationPostcode, getFormattedFare(), status);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Ride ride = (Ride) obj;
        return id.equals(ride.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}