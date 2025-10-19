package gofback.service;

import gofback.datasource.DriverDataMapper;
import gofback.datasource.RideDataMapper;
import gofback.datasource.RiderDataMapper;
import gofback.domain.*;
import gofback.service.DriverAvailabilityService;
import gofback.service.ServiceResult;

import java.math.BigDecimal;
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

    private final RideDataMapper rideDataMapper;
    private final DriverAvailabilityService availabilityService;
    private final FareCalculator fareCalculator;
    private final RiderDataMapper riderDataMapper;
    private final DriverDataMapper driverDataMapper;

    public RideService() {
        this(new RiderDataMapper(), new DriverDataMapper());
    }

    public RideService(RiderDataMapper riderDataMapper, DriverDataMapper driverDataMapper) {
        this(new RideDataMapper(riderDataMapper, driverDataMapper),
             new DriverAvailabilityService(),
             new FareCalculator(),
             riderDataMapper,
             driverDataMapper);
    }

    // Constructor for testing with dependency injection
    public RideService(RideDataMapper rideDataMapper,
                       DriverAvailabilityService availabilityService,
                       FareCalculator fareCalculator) {
        this(rideDataMapper, availabilityService, fareCalculator, new RiderDataMapper(), new DriverDataMapper());
    }

    public RideService(RideDataMapper rideDataMapper,
                       DriverAvailabilityService availabilityService,
                       FareCalculator fareCalculator,
                       RiderDataMapper riderDataMapper,
                       DriverDataMapper driverDataMapper) {
        this.rideDataMapper = rideDataMapper;
        this.availabilityService = availabilityService;
        this.fareCalculator = fareCalculator;
        this.riderDataMapper = riderDataMapper;
        this.driverDataMapper = driverDataMapper;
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


            // Ensure rider exists before proceeding
            Rider rider = riderDataMapper.findById(riderId);
            if (rider == null) {
                return ServiceResult.failure("Rider not found");
            }

            // Calculate fare using business rules
            BigDecimal fareEstimate = fareCalculator.calculateFare(pickupPostcode, destinationPostcode);

            // Create ride domain object (includes validation)
            Ride ride = new Ride(rider, pickupPostcode, destinationPostcode, fareEstimate);
            rider.addRide(ride);

            // Save to database
            boolean saved = rideDataMapper.save(ride);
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


            // Ensure rider exists before proceeding
            Rider rider = riderDataMapper.findById(riderId);
            if (rider == null) {
                return ServiceResult.failure("Rider not found");
            }

            // Calculate fare using business rules
            BigDecimal fareEstimate = fareCalculator.calculateFare(pickupPostcode, destinationPostcode);

            // Create scheduled ride domain object (includes validation for scheduled time)
            Ride ride = new Ride(rider, pickupPostcode, destinationPostcode, fareEstimate, scheduledTime);
            rider.addRide(ride);

            // Save to database
            boolean saved = rideDataMapper.save(ride);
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
            List<Ride> requestedRides = rideDataMapper.getAvailableRides();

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
            Ride ride = rideDataMapper.findById(rideId);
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

            Driver driver = driverDataMapper.findById(driverId);
            if (driver == null) {
                return ServiceResult.failure("Driver not found");
            }

            // Business logic validation through domain model
            if (!ride.canBeAcceptedBy(driverId, availabilities)) {
                if (!availabilities.isEmpty() && !ride.isWithinAvailabilityWindow(availabilities)) {
                    return ServiceResult.failure("Ride is outside your availability window");
                } else {
                    return ServiceResult.failure("Ride cannot be accepted");
                }
            }

            // Accept the ride (domain model handles status transition validation)
            ride.acceptRide(driver);

            // Update in database with concurrency control
            boolean updated = rideDataMapper.acceptRide(rideId, driverId);
            if (updated) {
                return ServiceResult.success(ride, "Ride accepted successfully");
            } else {
                return ServiceResult.failure("Ride status has changed. Please refresh and try again.");
            }

        } catch (IllegalStateException e) {
            return ServiceResult.failure("Cannot accept ride: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Update ride status (for driver workflow: ACCEPTED -> ENROUTE -> COMPLETED)
     * Includes concurrency control to prevent race conditions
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
            Ride ride = rideDataMapper.findById(rideId);
            if (ride == null) {
                return ServiceResult.failure("Ride not found");
            }

            // Capture current status for concurrency control
            RideStatus currentStatus = ride.getStatus();

            // Update status (domain model handles validation)
            ride.updateStatus(newStatus);

            // Update in database with concurrency control
            int rowsAffected = rideDataMapper.updateRideStatus(rideId, currentStatus, newStatus);
            if (rowsAffected > 0) {
                return ServiceResult.success(ride, "Ride status updated to " + newStatus.getDisplayName());
            } else {
                return ServiceResult.failure("Ride status has changed. Please refresh and try again.");
            }

        } catch (IllegalStateException e) {
            return ServiceResult.failure("Invalid status transition: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Cancel a ride (for riders)
     * Includes concurrency control to prevent cancelling rides that are already enroute
     */
    public ServiceResult<Ride> cancelRide(String rideId) {
        try {
            if (rideId == null || rideId.trim().isEmpty()) {
                return ServiceResult.failure("Ride ID cannot be empty");
            }

            // Get the ride
            Ride ride = rideDataMapper.findById(rideId);
            if (ride == null) {
                return ServiceResult.failure("Ride not found");
            }

            // Check if ride can be cancelled (domain model validation)
            if (!ride.canBeCancelled()) {
                return ServiceResult.failure("Cannot cancel ride: Ride is already " + ride.getStatus().getDisplayName());
            }

            // Cancel the ride (domain model handles validation)
            ride.cancelRide();

            // Update in database with concurrency control
            int rowsAffected = rideDataMapper.cancelRideIfPending(rideId);
            if (rowsAffected > 0) {
                return ServiceResult.success(ride, "Ride cancelled successfully");
            } else {
                return ServiceResult.failure("Ride status has changed. Please refresh and try again.");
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

            List<Ride> rides = rideDataMapper.getRidesByRiderId(riderId);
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

            List<Ride> rides = rideDataMapper.getRidesByDriverId(driverId);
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

            Ride ride = rideDataMapper.findById(rideId);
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
     * Complete a ride (Driver completes the ride)
     * Business rules:
     * - Set the status of the ride to COMPLETED
     * - Deduct the ride's fare from the rider's wallet
     * - Credit the fare to the driver's wallet
     * - Create a payment record that includes the amount, the ride reference, and the time when the payment took place
     */
    public ServiceResult<Payment> completeRide(String rideId) {
        try {
            if (rideId == null || rideId.trim().isEmpty()) {
                return ServiceResult.failure("Ride ID cannot be empty");
            }

            // Get the ride
            Ride ride = rideDataMapper.findById(rideId);
            if (ride == null) {
                return ServiceResult.failure("Ride not found");
            }

            // Validate ride status - must be ENROUTE to complete
            if (ride.getStatus() != RideStatus.ENROUTE) {
                return ServiceResult.failure("Ride must be in ENROUTE status to be completed. Current status: " + ride.getStatus().getDisplayName());
            }

            // Validate that ride has a driver assigned
            if (ride.getDriver() == null) {
                return ServiceResult.failure("Ride has no driver assigned");
            }

            String riderId = ride.getRiderId();
            String driverId = ride.getDriverId();
            BigDecimal fareAmount = ride.getFareEstimate();
            String currency = "AUD";

            // Initialize services
            WalletService walletService = new WalletService();
            PaymentService paymentService = new PaymentService();

            // 1. Check if rider has sufficient funds
            ServiceResult<Boolean> sufficientFundsResult = walletService.hasSufficientFunds(riderId, fareAmount);
            if (!sufficientFundsResult.isSuccess()) {
                return ServiceResult.failure("Error checking rider's wallet: " + sufficientFundsResult.getMessage());
            }
            if (!sufficientFundsResult.getData()) {
                return ServiceResult.failure("Rider has insufficient funds to complete the ride. Required: " + currency + " " + fareAmount);
            }

            // 2. Deduct fare from rider's wallet
            ServiceResult<Wallet> deductResult = walletService.deductFunds(riderId, fareAmount);
            if (!deductResult.isSuccess()) {
                return ServiceResult.failure("Failed to deduct fare from rider's wallet: " + deductResult.getMessage());
            }

            // 3. Credit fare to driver's wallet
            ServiceResult<Wallet> creditResult = walletService.creditFunds(driverId, fareAmount);
            if (!creditResult.isSuccess()) {
                // Rollback: refund the rider
                walletService.creditFunds(riderId, fareAmount);
                return ServiceResult.failure("Failed to credit fare to driver's wallet: " + creditResult.getMessage());
            }

            // 4. Update ride status to COMPLETED
            ride.updateStatus(RideStatus.COMPLETED);
            boolean rideUpdated = rideDataMapper.update(ride);
            if (!rideUpdated) {
                // Rollback: refund rider and deduct from driver
                walletService.creditFunds(riderId, fareAmount);
                walletService.deductFunds(driverId, fareAmount);
                return ServiceResult.failure("Failed to update ride status to COMPLETED");
            }

            // 5. Create payment record
            ServiceResult<Payment> paymentResult = paymentService.createPayment(fareAmount, currency, rideId);
            if (!paymentResult.isSuccess()) {
                // Note: At this point, wallets have been updated and ride is completed
                // Payment record creation failure is logged but not rolled back
                // Consider implementing a proper transaction management system
                System.err.println("Warning: Ride completed but payment record creation failed: " + paymentResult.getMessage());
                return ServiceResult.failure("Ride completed but payment record creation failed: " + paymentResult.getMessage());
            }

            Payment payment = paymentResult.getData();
            return ServiceResult.success(payment,
                String.format("Ride completed successfully. Fare of %s %.2f deducted from rider and credited to driver.",
                    currency, fareAmount));

        } catch (IllegalStateException e) {
            return ServiceResult.failure("Cannot complete ride: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error completing ride: " + e.getMessage());
        }
    }

}
