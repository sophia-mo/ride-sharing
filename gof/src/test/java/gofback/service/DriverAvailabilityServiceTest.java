package gofback.service;

import gofback.domain.DriverAvailability;
import gofback.domain.DayOfWeek;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for DriverAvailabilityService
 * Part 1B - Testing the service layer
 */
class DriverAvailabilityServiceTest {

    private DriverAvailabilityService service;

    @BeforeEach
    void setUp() {
        service = new DriverAvailabilityService();
    }

    @Test
    void testSetDriverAvailability_Success() {
        ServiceResult<DriverAvailability> result = service.setDriverAvailability(
            "driver-001", "MONDAY", "09:00", "17:00");
        
        assertTrue(result.isSuccess());
        assertNotNull(result.getData());
        assertEquals("driver-001", result.getData().getDriverId());
        assertEquals(DayOfWeek.MONDAY, result.getData().getDayOfWeek());
    }

    @Test
    void testSetDriverAvailability_InvalidDriverId() {
        ServiceResult<DriverAvailability> result = service.setDriverAvailability(
            "", "MONDAY", "09:00", "17:00");
        
        assertTrue(result.isFailure());
        assertTrue(result.getMessage().contains("Driver ID cannot be empty"));
    }

    @Test
    void testSetDriverAvailability_InvalidTime() {
        ServiceResult<DriverAvailability> result = service.setDriverAvailability(
            "driver-001", "MONDAY", "17:00", "09:00");
        
        assertTrue(result.isFailure());
        assertTrue(result.getMessage().contains("Invalid input"));
    }

    @Test
    void testSetDriverAvailability_InvalidDayOfWeek() {
        ServiceResult<DriverAvailability> result = service.setDriverAvailability(
            "driver-001", "INVALID_DAY", "09:00", "17:00");
        
        assertTrue(result.isFailure());
    }

    @Test
    void testSetDriverAvailability_OutsideBusinessHours() {
        ServiceResult<DriverAvailability> result = service.setDriverAvailability(
            "driver-001", "MONDAY", "02:00", "04:00");
        
        assertTrue(result.isFailure());
        assertTrue(result.getMessage().contains("business hours"));
    }

    @Test
    void testGetDriverAvailabilities_EmptyDriverId() {
        ServiceResult<?> result = service.getDriverAvailabilities("");
        
        assertTrue(result.isFailure());
        assertTrue(result.getMessage().contains("Driver ID cannot be empty"));
    }
}