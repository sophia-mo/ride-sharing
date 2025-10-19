package gofback.service;

import gofback.concurrency.ConcurrencyException;
import gofback.concurrency.LockConfiguration;
import gofback.concurrency.LockManager;
import gofback.datasource.DriverDataMapper;
import gofback.datasource.PaymentRecordDataMapper;
import gofback.datasource.RideDataMapper;
import gofback.datasource.RiderDataMapper;
import gofback.datasource.WalletDataMapper;
import gofback.domain.*;
import gofback.jdbc.Connector;
import gofback.service.DriverAvailabilityService;
import gofback.service.ServiceResult;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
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
    private final WalletService walletService;
    private final WalletDataMapper walletDataMapper;
    private final PaymentRecordDataMapper paymentRecordDataMapper;

    public RideService() {
        this(new RiderDataMapper(), new DriverDataMapper());
    }

    public RideService(RiderDataMapper riderDataMapper, DriverDataMapper driverDataMapper) {
        this(new RideDataMapper(riderDataMapper, driverDataMapper),
             new DriverAvailabilityService(),
             new FareCalculator(),
             riderDataMapper,
             driverDataMapper,
             new WalletService(),
             new WalletDataMapper(),
             new PaymentRecordDataMapper());
    }

    // Constructor for testing with dependency injection
    public RideService(RideDataMapper rideDataMapper,
                       DriverAvailabilityService availabilityService,
                       FareCalculator fareCalculator) {
        this(rideDataMapper, availabilityService, fareCalculator, new RiderDataMapper(), new DriverDataMapper(), new WalletService(), new WalletDataMapper(), new PaymentRecordDataMapper());
    }

    public RideService(RideDataMapper rideDataMapper,
                       DriverAvailabilityService availabilityService,
                       FareCalculator fareCalculator,
                       RiderDataMapper riderDataMapper,
                       DriverDataMapper driverDataMapper) {
        this(rideDataMapper, availabilityService, fareCalculator, riderDataMapper, driverDataMapper, new WalletService(), new WalletDataMapper(), new PaymentRecordDataMapper());
    }

    public RideService(RideDataMapper rideDataMapper,
                       DriverAvailabilityService availabilityService,
                       FareCalculator fareCalculator,
                       RiderDataMapper riderDataMapper,
                       DriverDataMapper driverDataMapper,
                       WalletService walletService,
                       WalletDataMapper walletDataMapper,
                       PaymentRecordDataMapper paymentRecordDataMapper) {
        this.rideDataMapper = rideDataMapper;
        this.availabilityService = availabilityService;
        this.fareCalculator = fareCalculator;
        this.riderDataMapper = riderDataMapper;
        this.driverDataMapper = driverDataMapper;
        this.walletService = walletService;
        this.walletDataMapper = walletDataMapper;
        this.paymentRecordDataMapper = paymentRecordDataMapper;
    }

    /**
     * Request a new ride (Requirement 8: Request Ride - Rider)
     * Business rules:
     * - Rider cannot have any active rides (REQUESTED, ACCEPTED, ENROUTE)
     * - Rider must have sufficient wallet balance for the fare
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

            // Business Rule 1: Check if rider has any active rides
            if (rideDataMapper.hasActiveRides(riderId)) {
                return ServiceResult.failure("You already have an active ride. Please complete or cancel it before requesting a new one.");
            }

            // Calculate fare using business rules
            BigDecimal fareEstimate = fareCalculator.calculateFare(pickupPostcode, destinationPostcode);

            // Business Rule 2: Check if rider has sufficient wallet balance
            ServiceResult<Boolean> balanceCheck = walletService.hasSufficientFunds(riderId, fareEstimate);
            if (!balanceCheck.isSuccess()) {
                return ServiceResult.failure("Error checking wallet balance: " + balanceCheck.getMessage());
            }
            if (!balanceCheck.getData()) {
                return ServiceResult.failure("Insufficient wallet balance. Please add funds before requesting a ride.");
            }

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
     * - Rider cannot have any active rides (REQUESTED, ACCEPTED, ENROUTE)
     * - Rider must have sufficient wallet balance for the fare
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

            // Business Rule 1: Check if rider has any active rides
            if (rideDataMapper.hasActiveRides(riderId)) {
                return ServiceResult.failure("You already have an active ride. Please complete or cancel it before requesting a new one.");
            }

            // Calculate fare using business rules
            BigDecimal fareEstimate = fareCalculator.calculateFare(pickupPostcode, destinationPostcode);

            // Business Rule 2: Check if rider has sufficient wallet balance
            ServiceResult<Boolean> balanceCheck = walletService.hasSufficientFunds(riderId, fareEstimate);
            if (!balanceCheck.isSuccess()) {
                return ServiceResult.failure("Error checking wallet balance: " + balanceCheck.getMessage());
            }
            if (!balanceCheck.getData()) {
                return ServiceResult.failure("Insufficient wallet balance. Please add funds before requesting a ride.");
            }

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
     *
     * Uses pessimistic locking to prevent concurrent acceptance by multiple drivers.
     */
    public ServiceResult<Ride> acceptRide(String rideId, String driverId) {
        // Input validation
        if (rideId == null || rideId.trim().isEmpty()) {
            return ServiceResult.failure("Ride ID cannot be empty");
        }
        if (driverId == null || driverId.trim().isEmpty()) {
            return ServiceResult.failure("Driver ID cannot be empty");
        }

        String lockOwner = Thread.currentThread().getName();
        LockManager lockManager = LockManager.getInstance();

        try {
            // Acquire pessimistic lock with timeout and retry
            lockManager.acquireLockWithTimeout(
                rideId,
                lockOwner,
                LockConfiguration.LOCK_TIMEOUT_MS,
                LockConfiguration.MAX_RETRY_ATTEMPTS
            );

            try {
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

            } finally {
                // Always release lock, even if operation fails
                lockManager.releaseLock(rideId, lockOwner);
            }

        } catch (ConcurrencyException e) {
            return ServiceResult.failure("Ride is currently being processed by another request. Please try again.");
        } catch (IllegalStateException e) {
            return ServiceResult.failure("Cannot accept ride: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Update ride status (for driver workflow: ACCEPTED -> ENROUTE -> COMPLETED)
     * Includes concurrency control to prevent race conditions.
     *
     * Uses pessimistic locking to ensure thread-safe status transitions.
     */
    public ServiceResult<Ride> updateRideStatus(String rideId, String newStatusString) {
        // Input validation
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

        String lockOwner = Thread.currentThread().getName();
        LockManager lockManager = LockManager.getInstance();

        try {
            // Acquire pessimistic lock with timeout and retry
            lockManager.acquireLockWithTimeout(
                rideId,
                lockOwner,
                LockConfiguration.LOCK_TIMEOUT_MS,
                LockConfiguration.MAX_RETRY_ATTEMPTS
            );

            try {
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

            } finally {
                // Always release lock, even if operation fails
                lockManager.releaseLock(rideId, lockOwner);
            }

        } catch (ConcurrencyException e) {
            return ServiceResult.failure("Ride is currently being processed by another request. Please try again.");
        } catch (IllegalStateException e) {
            return ServiceResult.failure("Invalid status transition: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Cancel a ride (for riders)
     * Includes concurrency control to prevent cancelling rides that are already enroute.
     *
     * Uses pessimistic locking to prevent race conditions with status updates.
     */
    public ServiceResult<Ride> cancelRide(String rideId) {
        // Input validation
        if (rideId == null || rideId.trim().isEmpty()) {
            return ServiceResult.failure("Ride ID cannot be empty");
        }

        String lockOwner = Thread.currentThread().getName();
        LockManager lockManager = LockManager.getInstance();

        try {
            // Acquire pessimistic lock with timeout and retry
            lockManager.acquireLockWithTimeout(
                rideId,
                lockOwner,
                LockConfiguration.LOCK_TIMEOUT_MS,
                LockConfiguration.MAX_RETRY_ATTEMPTS
            );

            try {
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

            } finally {
                // Always release lock, even if operation fails
                lockManager.releaseLock(rideId, lockOwner);
            }

        } catch (ConcurrencyException e) {
            return ServiceResult.failure("Ride is currently being processed by another request. Please try again.");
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
     * @ a ride (Requirement 7: Complete Ride - Driver)
     * ACID Transaction that performs:
     * 1. Update ride status to COMPLETED
     * 2. Deduct fare from rider's wallet
     * 3. Credit fare to driver's wallet
     * 4. Create payment record
     *
     * All operations succeed or all roll back.
     */
    public ServiceResult<Ride> completeRide(String rideId) {
        if (rideId == null || rideId.trim().isEmpty()) {
            return ServiceResult.failure("Ride ID cannot be empty");
        }

        String lockOwner = Thread.currentThread().getName();
        LockManager lockManager = LockManager.getInstance();

        try {
            // Acquire lock on ride
            lockManager.acquireLockWithTimeout(
                rideId,
                lockOwner,
                LockConfiguration.LOCK_TIMEOUT_MS,
                LockConfiguration.MAX_RETRY_ATTEMPTS
            );

            try {
                // Get the ride
                Ride ride = rideDataMapper.findById(rideId);
                if (ride == null) {
                    return ServiceResult.failure("Ride not found");
                }

                // Validate ride is in ENROUTE status
                if (ride.getStatus() != RideStatus.ENROUTE) {
                    return ServiceResult.failure("Ride must be in ENROUTE status to complete. Current status: " + ride.getStatus().getDisplayName());
                }

                String riderId = ride.getRiderId();
                String driverId = ride.getDriverId();
                BigDecimal fareAmount = ride.getFareEstimate();

                // Acquire locks on both wallets to prevent concurrent modifications
                lockManager.acquireLockWithTimeout("wallet:" + riderId, lockOwner, LockConfiguration.LOCK_TIMEOUT_MS, LockConfiguration.MAX_RETRY_ATTEMPTS);
                try {
                    lockManager.acquireLockWithTimeout("wallet:" + driverId, lockOwner, LockConfiguration.LOCK_TIMEOUT_MS, LockConfiguration.MAX_RETRY_ATTEMPTS);
                    try {
                        // Start database transaction
                        Connection conn = null;
                        try {
                            conn = Connector.getConnection();
                            conn.setAutoCommit(false); // Begin transaction

                            // Step 1: Update ride status to COMPLETED
                            int rowsUpdated = rideDataMapper.updateRideStatus(rideId, RideStatus.ENROUTE, RideStatus.COMPLETED, conn);
                            if (rowsUpdated == 0) {
                                conn.rollback();
                                return ServiceResult.failure("Ride status has changed. Please refresh and try again.");
                            }

                            // Step 2: Get rider wallet and validate funds
                            Wallet riderWallet = walletDataMapper.findByUserId(riderId);
                            if (riderWallet == null) {
                                conn.rollback();
                                return ServiceResult.failure("Rider wallet not found");
                            }
                            if (!riderWallet.hasSufficientFunds(fareAmount)) {
                                conn.rollback();
                                return ServiceResult.failure("Rider has insufficient funds to complete payment");
                            }

                            // Step 3: Get driver wallet
                            Wallet driverWallet = walletDataMapper.findByUserId(driverId);
                            if (driverWallet == null) {
                                conn.rollback();
                                return ServiceResult.failure("Driver wallet not found");
                            }

                            // Step 4: Deduct from rider wallet
                            boolean deducted = riderWallet.deductFunds(fareAmount);
                            if (!deducted) {
                                conn.rollback();
                                return ServiceResult.failure("Failed to deduct funds from rider wallet");
                            }
                            boolean riderUpdated = walletDataMapper.updateBalance(riderId, riderWallet.getBalance(), conn);
                            if (!riderUpdated) {
                                conn.rollback();
                                return ServiceResult.failure("Failed to update rider wallet balance");
                            }

                            // Step 5: Credit to driver wallet
                            driverWallet.addFunds(fareAmount);
                            boolean driverUpdated = walletDataMapper.updateBalance(driverId, driverWallet.getBalance(), conn);
                            if (!driverUpdated) {
                                conn.rollback();
                                return ServiceResult.failure("Failed to update driver wallet balance");
                            }

                            // Step 6: Create payment record
                            PaymentRecord paymentRecord = new PaymentRecord(fareAmount, riderWallet.getCurrency(), rideId);
                            boolean paymentSaved = paymentRecordDataMapper.save(paymentRecord, conn);
                            if (!paymentSaved) {
                                conn.rollback();
                                return ServiceResult.failure("Failed to create payment record");
                            }

                            // Commit transaction - all operations succeeded
                            conn.commit();

                            // Update domain model status
                            ride.updateStatus(RideStatus.COMPLETED);

                            return ServiceResult.success(ride, "Ride completed successfully. Payment of " + riderWallet.getCurrency() + " " + fareAmount + " processed.");

                        } catch (SQLException e) {
                            if (conn != null) {
                                try {
                                    conn.rollback();
                                } catch (SQLException rollbackEx) {
                                    System.err.println("Error rolling back transaction: " + rollbackEx.getMessage());
                                }
                            }
                            return ServiceResult.failure("Database error during ride completion: " + e.getMessage());
                        } finally {
                            if (conn != null) {
                                try {
                                    conn.setAutoCommit(true); // Restore auto-commit
                                    conn.close();
                                } catch (SQLException e) {
                                    System.err.println("Error closing connection: " + e.getMessage());
                                }
                            }
                        }
                    } finally {
                        lockManager.releaseLock("wallet:" + driverId, lockOwner);
                    }
                } finally {
                    lockManager.releaseLock("wallet:" + riderId, lockOwner);
                }

            } finally {
                lockManager.releaseLock(rideId, lockOwner);
            }

        } catch (ConcurrencyException e) {
            return ServiceResult.failure("Ride or wallet is currently being processed. Please try again.");
        } catch (IllegalStateException e) {
            return ServiceResult.failure("Invalid operation: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

}
