package gofback;

import gofback.service.DriverAvailabilityService;
import gofback.service.ServiceResult;
import gofback.domain.DriverAvailability;
import gofback.domain.DayOfWeek;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

/**
 * Integration test for Part 1B - Driver Availability functionality
 */
public class IntegrationTest {

    @Test
    public void testCompleteDriverAvailabilityWorkflow() {
        DriverAvailabilityService service = new DriverAvailabilityService();
        String driverId = "test-driver-001";

        // Test 1: Set availability successfully
        ServiceResult<DriverAvailability> result1 = service.setDriverAvailability(
            driverId, "MONDAY", "09:00", "17:00"
        );
        assertTrue(result1.isSuccess(), "Should successfully set availability");
        assertNotNull(result1.getData());
        assertEquals(driverId, result1.getData().getDriverId());
        assertEquals(DayOfWeek.MONDAY, result1.getData().getDayOfWeek());

        // Test 2: Get availabilities
        ServiceResult<List<DriverAvailability>> result2 = service.getDriverAvailabilities(driverId);
        assertTrue(result2.isSuccess(), "Should retrieve availabilities");
        assertEquals(1, result2.getData().size());

        // Test 3: Add another availability for different day
        ServiceResult<DriverAvailability> result3 = service.setDriverAvailability(
            driverId, "FRIDAY", "10:00", "18:00"
        );
        assertTrue(result3.isSuccess(), "Should add Friday availability");

        // Test 4: Verify two availabilities exist
        ServiceResult<List<DriverAvailability>> result4 = service.getDriverAvailabilities(driverId);
        assertTrue(result4.isSuccess());
        assertEquals(2, result4.getData().size());

        // Test 5: Try to add conflicting availability (should fail)
        ServiceResult<DriverAvailability> result5 = service.setDriverAvailability(
            driverId, "MONDAY", "16:00", "20:00"
        );
        assertTrue(result5.isFailure(), "Should fail due to conflict");

        // Test 6: Validate schedule
        ServiceResult<String> result6 = service.validateAvailabilitySchedule(driverId);
        assertTrue(result6.isSuccess(), "Schedule should be valid");

        // Test 7: Clear all availabilities
        ServiceResult<String> result7 = service.clearAllDriverAvailabilities(driverId);
        assertTrue(result7.isSuccess(), "Should clear all availabilities");

        // Test 8: Verify no availabilities remain
        ServiceResult<List<DriverAvailability>> result8 = service.getDriverAvailabilities(driverId);
        assertTrue(result8.isSuccess());
        assertTrue(result8.getData().isEmpty(), "Should have no availabilities after clear");

        System.out.println("✅ All integration tests passed!");
        System.out.println("✅ Part 1B implementation is working correctly!");
    }

    @Test
    public void testBusinessRulesValidation() {
        DriverAvailabilityService service = new DriverAvailabilityService();

        // Test invalid time (end before start)
        ServiceResult<DriverAvailability> result1 = service.setDriverAvailability(
            "driver-001", "TUESDAY", "17:00", "09:00"
        );
        assertTrue(result1.isFailure(), "Should fail for invalid time range");

        // Test outside business hours
        ServiceResult<DriverAvailability> result2 = service.setDriverAvailability(
            "driver-001", "WEDNESDAY", "02:00", "04:00"
        );
        assertTrue(result2.isFailure(), "Should fail for hours outside business range");

        // Test invalid day
        ServiceResult<DriverAvailability> result3 = service.setDriverAvailability(
            "driver-001", "INVALID_DAY", "09:00", "17:00"
        );
        assertTrue(result3.isFailure(), "Should fail for invalid day");

        System.out.println("✅ Business rules validation tests passed!");
    }

    @Test
    public void testDomainModelBehavior() {
        // Test TimeSlot behavior
        try {
            gofback.domain.TimeSlot timeSlot = new gofback.domain.TimeSlot("09:00", "17:00");
            assertEquals(480, timeSlot.getDurationMinutes());
            assertTrue(timeSlot.isValidBusinessHours());
            
            gofback.domain.TimeSlot overlapping = new gofback.domain.TimeSlot("16:00", "18:00");
            assertTrue(timeSlot.overlapsWith(overlapping));
            
            System.out.println("✅ Domain model behavior tests passed!");
        } catch (Exception e) {
            fail("Domain model should work correctly: " + e.getMessage());
        }
    }
}