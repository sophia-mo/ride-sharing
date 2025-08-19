package gofback.domain;

import java.util.UUID;

/**
 * Rich Domain Object representing driver availability schedule.
 * Part 1B - Domain Model Pattern implementation with business behavior
 */
public class DriverAvailability {
    private String id;
    private String driverId;
    private DayOfWeek dayOfWeek;
    private TimeSlot timeSlot;

    // Constructor for new availability (generates ID)
    public DriverAvailability(String driverId, DayOfWeek dayOfWeek, TimeSlot timeSlot) {
        this.id = UUID.randomUUID().toString();
        this.driverId = driverId;
        this.dayOfWeek = dayOfWeek;
        this.timeSlot = timeSlot;
        
        validateAvailability();
    }

    // Constructor for existing availability (from database)
    public DriverAvailability(String id, String driverId, DayOfWeek dayOfWeek, TimeSlot timeSlot) {
        this.id = id;
        this.driverId = driverId;
        this.dayOfWeek = dayOfWeek;
        this.timeSlot = timeSlot;
        
        validateAvailability();
    }

    /**
     * Business logic: Validate availability rules
     */
    private void validateAvailability() {
        if (driverId == null || driverId.trim().isEmpty()) {
            throw new IllegalArgumentException("Driver ID cannot be null or empty");
        }
        if (dayOfWeek == null) {
            throw new IllegalArgumentException("Day of week cannot be null");
        }
        if (timeSlot == null) {
            throw new IllegalArgumentException("Time slot cannot be null");
        }
        if (!timeSlot.isValidBusinessHours()) {
            throw new IllegalArgumentException("Availability must be within business hours (6:00 AM - 11:00 PM)");
        }
    }

    /**
     * Business logic: Check if this availability conflicts with another
     */
    public boolean conflictsWith(DriverAvailability other) {
        if (!this.dayOfWeek.equals(other.dayOfWeek)) {
            return false;
        }
        return this.timeSlot.overlapsWith(other.timeSlot);
    }

    /**
     * Business logic: Check if driver is available at a specific time
     */
    public boolean isAvailableAt(DayOfWeek day, String time) {
        if (!this.dayOfWeek.equals(day)) {
            return false;
        }
        try {
            java.time.LocalTime checkTime = java.time.LocalTime.parse(time);
            return !checkTime.isBefore(timeSlot.getStartTime()) && 
                   checkTime.isBefore(timeSlot.getEndTime());
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Business logic: Get availability duration in hours
     */
    public double getDurationHours() {
        return timeSlot.getDurationMinutes() / 60.0;
    }

    /**
     * Business logic: Check if it's a full day availability (8+ hours)
     */
    public boolean isFullDayAvailability() {
        return getDurationHours() >= 8.0;
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getDriverId() {
        return driverId;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public TimeSlot getTimeSlot() {
        return timeSlot;
    }

    public String getStartTime() {
        return timeSlot.getStartTimeString();
    }

    public String getEndTime() {
        return timeSlot.getEndTimeString();
    }

    // Setters for updates (with validation)
    public void updateTimeSlot(TimeSlot newTimeSlot) {
        if (newTimeSlot == null) {
            throw new IllegalArgumentException("Time slot cannot be null");
        }
        if (!newTimeSlot.isValidBusinessHours()) {
            throw new IllegalArgumentException("Time slot must be within business hours");
        }
        this.timeSlot = newTimeSlot;
    }

    public void updateDayOfWeek(DayOfWeek newDayOfWeek) {
        if (newDayOfWeek == null) {
            throw new IllegalArgumentException("Day of week cannot be null");
        }
        this.dayOfWeek = newDayOfWeek;
    }

    @Override
    public String toString() {
        return String.format("DriverAvailability{driver=%s, day=%s, time=%s}", 
                           driverId, dayOfWeek, timeSlot);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        DriverAvailability that = (DriverAvailability) obj;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}