package gofback.service;

import java.util.List;

import gofback.datasource.DriverAvailabilityDataMapper;
import gofback.domain.DayOfWeek;
import gofback.domain.DriverAvailability;
import gofback.domain.TimeSlot;

/**
 * Service layer for Driver Availability business logic coordination.
 */
public class DriverAvailabilityService {
    
    private final DriverAvailabilityDataMapper availabilityDataMapper;
    
    public DriverAvailabilityService() {
        this.availabilityDataMapper = new DriverAvailabilityDataMapper();
    }
    
    // Constructor for testing with mock DataMapper
    public DriverAvailabilityService(DriverAvailabilityDataMapper availabilityDataMapper) {
        this.availabilityDataMapper = availabilityDataMapper;
    }

    /**
     * Set driver availability for a specific day and time.
     * Business rules:
     * - Validates input parameters
     * - Checks for conflicts with existing availability
     * - Ensures business hour constraints
     */
    public ServiceResult<DriverAvailability> setDriverAvailability(String driverId, String dayOfWeek, String startTime, String endTime) {
        try {
            // Input validation
            if (driverId == null || driverId.trim().isEmpty()) {
                return ServiceResult.failure("Driver ID cannot be empty");
            }
            
            // Parse and validate input
            DayOfWeek day = DayOfWeek.fromString(dayOfWeek);
            TimeSlot timeSlot = new TimeSlot(startTime, endTime);
            
            // Create domain object (this validates business rules)
            DriverAvailability newAvailability = new DriverAvailability(driverId, day, timeSlot);
            
            // Check for existing overlapping availability and merge if found
            List<DriverAvailability> existingAvailabilities = availabilityDataMapper.getAvailabilitiesByDriverId(driverId);
            for (DriverAvailability existing : existingAvailabilities) {
                if (existing.conflictsWith(newAvailability)) {
                    // Merge overlapping time slots
                    TimeSlot mergedTimeSlot = existing.getTimeSlot().mergeWith(newAvailability.getTimeSlot());
                    existing.updateTimeSlot(mergedTimeSlot);

                    // Update the existing availability in database
                    boolean updated = availabilityDataMapper.updateAvailability(existing);
                    if (updated) {
                        return ServiceResult.success(existing,
                            String.format("Merged with existing availability. New time: %s", mergedTimeSlot));
                    } else {
                        return ServiceResult.failure("Failed to update merged availability in database");
                    }
                }
            }
            
            // Save to database
            boolean saved = availabilityDataMapper.saveAvailability(newAvailability);
            if (saved) {
                return ServiceResult.success(newAvailability, "Availability set successfully");
            } else {
                return ServiceResult.failure("Failed to save availability to database");
            }
            
        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Get all availabilities for a driver
     */
    public ServiceResult<List<DriverAvailability>> getDriverAvailabilities(String driverId) {
        try {
            if (driverId == null || driverId.trim().isEmpty()) {
                return ServiceResult.failure("Driver ID cannot be empty");
            }
            
            List<DriverAvailability> availabilities = availabilityDataMapper.getAvailabilitiesByDriverId(driverId);
            return ServiceResult.success(availabilities, "Retrieved " + availabilities.size() + " availability records");
            
        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving availabilities: " + e.getMessage());
        }
    }

    /**
     * Update existing availability
     */
    public ServiceResult<DriverAvailability> updateDriverAvailability(String availabilityId, String dayOfWeek, String startTime, String endTime) {
        try {
            // Get existing availability
            DriverAvailability existing = availabilityDataMapper.getAvailabilityById(availabilityId);
            if (existing == null) {
                return ServiceResult.failure("Availability not found");
            }
            
            // Parse new values
            DayOfWeek newDay = DayOfWeek.fromString(dayOfWeek);
            TimeSlot newTimeSlot = new TimeSlot(startTime, endTime);
            
            // Update domain object (validates business rules)
            existing.updateDayOfWeek(newDay);
            existing.updateTimeSlot(newTimeSlot);
            
            // Check for conflicts with other availabilities
            List<DriverAvailability> otherAvailabilities = availabilityDataMapper.getAvailabilitiesByDriverId(existing.getDriverId());
            for (DriverAvailability other : otherAvailabilities) {
                if (!other.getId().equals(availabilityId) && other.conflictsWith(existing)) {
                    return ServiceResult.failure(String.format(
                        "Update would conflict with existing availability: %s on %s", 
                        other.getTimeSlot(), other.getDayOfWeek()));
                }
            }
            
            // Update in database
            boolean updated = availabilityDataMapper.updateAvailability(existing);
            if (updated) {
                return ServiceResult.success(existing, "Availability updated successfully");
            } else {
                return ServiceResult.failure("Failed to update availability in database");
            }
            
        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Delete availability
     */
    public ServiceResult<String> deleteDriverAvailability(String availabilityId) {
        try {
            if (availabilityId == null || availabilityId.trim().isEmpty()) {
                return ServiceResult.failure("Availability ID cannot be empty");
            }
            
            boolean deleted = availabilityDataMapper.deleteAvailability(availabilityId);
            if (deleted) {
                return ServiceResult.success(availabilityId, "Availability deleted successfully");
            } else {
                return ServiceResult.failure("Failed to delete availability or availability not found");
            }
            
        } catch (Exception e) {
            return ServiceResult.failure("Error deleting availability: " + e.getMessage());
        }
    }

    /**
     * Clear all availabilities for a driver
     */
    public ServiceResult<String> clearAllDriverAvailabilities(String driverId) {
        try {
            if (driverId == null || driverId.trim().isEmpty()) {
                return ServiceResult.failure("Driver ID cannot be empty");
            }
            
            boolean deleted = availabilityDataMapper.deleteAllAvailabilitiesForDriver(driverId);
            if (deleted) {
                return ServiceResult.success(driverId, "All availabilities cleared successfully");
            } else {
                return ServiceResult.failure("Failed to clear availabilities");
            }
            
        } catch (Exception e) {
            return ServiceResult.failure("Error clearing availabilities: " + e.getMessage());
        }
    }

    /**
     * Validate availability schedule (business logic)
     */
    public ServiceResult<String> validateAvailabilitySchedule(String driverId) {
        try {
            List<DriverAvailability> availabilities = availabilityDataMapper.getAvailabilitiesByDriverId(driverId);
            
            if (availabilities.isEmpty()) {
                return ServiceResult.success("No availability set", "Driver has no availability schedule");
            }
            
            // Business rule: Check total hours per week
            double totalHours = availabilities.stream()
                .mapToDouble(DriverAvailability::getDurationHours)
                .sum();
            
            if (totalHours < 10) {
                return ServiceResult.failure("Driver must be available for at least 10 hours per week");
            }
            
            if (totalHours > 60) {
                return ServiceResult.failure("Driver cannot be available for more than 60 hours per week");
            }
            
            return ServiceResult.success("Valid schedule", 
                String.format("Driver has valid schedule with %.1f hours per week", totalHours));
            
        } catch (Exception e) {
            return ServiceResult.failure("Error validating schedule: " + e.getMessage());
        }
    }
}