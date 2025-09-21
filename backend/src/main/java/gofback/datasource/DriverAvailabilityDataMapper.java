package gofback.datasource;

import gofback.domain.DriverAvailability;
import gofback.domain.DayOfWeek;
import gofback.domain.TimeSlot;
import gofback.jdbc.Connector;

import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Mapper for DriverAvailability.
 * Part 1B - Simple data source layer (not Data Mapper pattern yet)
 */
public class DriverAvailabilityDataMapper {

    /**
     * Save driver availability to database
     */
    public boolean saveAvailability(DriverAvailability availability) {
        String sql = "INSERT INTO driver_availability (id, day_of_week, start_time, end_time, driver_id) VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, availability.getId());
            stmt.setString(2, availability.getDayOfWeek().name());
            stmt.setTime(3, Time.valueOf(availability.getTimeSlot().getStartTime()));
            stmt.setTime(4, Time.valueOf(availability.getTimeSlot().getEndTime()));
            stmt.setString(5, availability.getDriverId());
            
            int result = stmt.executeUpdate();
            return result > 0;
            
        } catch (SQLException e) {
            System.err.println("Error saving availability: " + e.getMessage());
            return false;
        }
    }

    /**
     * Get all availabilities for a specific driver
     */
    public List<DriverAvailability> getAvailabilitiesByDriverId(String driverId) {
        List<DriverAvailability> availabilities = new ArrayList<>();
        String sql = "SELECT id, day_of_week, start_time, end_time, driver_id FROM driver_availability WHERE driver_id = ?";
        
        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, driverId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                try {
                    String id = rs.getString("id");
                    DayOfWeek dayOfWeek = DayOfWeek.fromString(rs.getString("day_of_week"));
                    
                    Time startTime = rs.getTime("start_time");
                    Time endTime = rs.getTime("end_time");
                    TimeSlot timeSlot = new TimeSlot(startTime.toLocalTime(), endTime.toLocalTime());
                    
                    DriverAvailability availability = new DriverAvailability(id, driverId, dayOfWeek, timeSlot);
                    availabilities.add(availability);
                } catch (Exception e) {
                    System.err.println("Error parsing availability record: " + e.getMessage());
                    // Continue with other records
                }
            }
            
        } catch (SQLException e) {
            System.err.println("Error retrieving availabilities: " + e.getMessage());
        }
        
        return availabilities;
    }

    /**
     * Update existing availability
     */
    public boolean updateAvailability(DriverAvailability availability) {
        String sql = "UPDATE driver_availability SET day_of_week = ?, start_time = ?, end_time = ? WHERE id = ?";
        
        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, availability.getDayOfWeek().name());
            stmt.setTime(2, Time.valueOf(availability.getTimeSlot().getStartTime()));
            stmt.setTime(3, Time.valueOf(availability.getTimeSlot().getEndTime()));
            stmt.setString(4, availability.getId());
            
            int result = stmt.executeUpdate();
            return result > 0;
            
        } catch (SQLException e) {
            System.err.println("Error updating availability: " + e.getMessage());
            return false;
        }
    }

    /**
     * Delete availability by ID
     */
    public boolean deleteAvailability(String availabilityId) {
        String sql = "DELETE FROM driver_availability WHERE id = ?";
        
        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, availabilityId);
            int result = stmt.executeUpdate();
            return result > 0;
            
        } catch (SQLException e) {
            System.err.println("Error deleting availability: " + e.getMessage());
            return false;
        }
    }

    /**
     * Delete all availabilities for a driver
     */
    public boolean deleteAllAvailabilitiesForDriver(String driverId) {
        String sql = "DELETE FROM driver_availability WHERE driver_id = ?";
        
        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, driverId);
            int result = stmt.executeUpdate();
            return result >= 0; // 0 is okay if no records existed
            
        } catch (SQLException e) {
            System.err.println("Error deleting driver availabilities: " + e.getMessage());
            return false;
        }
    }

    /**
     * Check if driver has availability for a specific day
     */
    public boolean hasAvailabilityForDay(String driverId, DayOfWeek dayOfWeek) {
        String sql = "SELECT COUNT(*) FROM driver_availability WHERE driver_id = ? AND day_of_week = ?";
        
        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, driverId);
            stmt.setString(2, dayOfWeek.name());
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
            
        } catch (SQLException e) {
            System.err.println("Error checking availability: " + e.getMessage());
        }
        
        return false;
    }

    /**
     * Get availability by ID
     */
    public DriverAvailability getAvailabilityById(String id) {
        String sql = "SELECT id, day_of_week, start_time, end_time, driver_id FROM driver_availability WHERE id = ?";
        
        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, id);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                String driverId = rs.getString("driver_id");
                DayOfWeek dayOfWeek = DayOfWeek.fromString(rs.getString("day_of_week"));
                
                Time startTime = rs.getTime("start_time");
                Time endTime = rs.getTime("end_time");
                TimeSlot timeSlot = new TimeSlot(startTime.toLocalTime(), endTime.toLocalTime());
                
                return new DriverAvailability(id, driverId, dayOfWeek, timeSlot);
            }
            
        } catch (SQLException e) {
            System.err.println("Error retrieving availability by ID: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Error parsing availability data: " + e.getMessage());
        }
        
        return null;
    }
}