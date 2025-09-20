package gofback.domain;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Value object representing a time range with validation.
 */
public class TimeSlot {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    
    private final LocalTime startTime;
    private final LocalTime endTime;

    public TimeSlot(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException("Start time and end time cannot be null");
        }
        if (startTime.isAfter(endTime) || startTime.equals(endTime)) {
            throw new IllegalArgumentException("Start time must be before end time");
        }
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public TimeSlot(String startTime, String endTime) {
        this(parseTime(startTime), parseTime(endTime));
    }

    private static LocalTime parseTime(String timeString) {
        try {
            return LocalTime.parse(timeString, TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid time format. Expected HH:mm, got: " + timeString);
        }
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getStartTimeString() {
        return startTime.format(TIME_FORMAT);
    }

    public String getEndTimeString() {
        return endTime.format(TIME_FORMAT);
    }

    /**
     * Business logic: Check if this time slot overlaps with another
     */
    public boolean overlapsWith(TimeSlot other) {
        return !this.endTime.isBefore(other.startTime) && 
               !other.endTime.isBefore(this.startTime);
    }

    /**
     * Business logic: Get duration in minutes
     */
    public long getDurationMinutes() {
        return java.time.Duration.between(startTime, endTime).toMinutes();
    }

    /**
     * Business logic: Merge this time slot with another overlapping time slot
     */
    public TimeSlot mergeWith(TimeSlot other) {
        if (!this.overlapsWith(other)) {
            throw new IllegalArgumentException("Cannot merge non-overlapping time slots");
        }

        LocalTime mergedStart = this.startTime.isBefore(other.startTime) ? this.startTime : other.startTime;
        LocalTime mergedEnd = this.endTime.isAfter(other.endTime) ? this.endTime : other.endTime;

        return new TimeSlot(mergedStart, mergedEnd);
    }

    /**
     * Validation: Check if time slot is valid (no business hours restriction)
     */
    public boolean isValidBusinessHours() {
        return true;  // Allow 24/7 availability
    }

    @Override
    public String toString() {
        return String.format("%s - %s", getStartTimeString(), getEndTimeString());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        TimeSlot timeSlot = (TimeSlot) obj;
        return startTime.equals(timeSlot.startTime) && endTime.equals(timeSlot.endTime);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(startTime, endTime);
    }
}