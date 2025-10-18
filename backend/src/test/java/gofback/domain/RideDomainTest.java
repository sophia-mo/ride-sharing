package gofback.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class RideDomainTest {

    @Test
    void rideRetainsAssociatedRiderObject() {
        Rider rider = new Rider("r-1", "Rita Rider", "rita@example.com", "secret");

        Ride ride = new Ride(rider, "3000", "3141", new BigDecimal("45.50"));

        assertSame(rider, ride.getRider(), "Ride should keep the exact Rider aggregate reference");
        assertEquals("r-1", ride.getRiderId());

        assertFalse(rider.getRideHistory().contains(ride), "No ride entries should be tracked until explicitly added");
        rider.addRide(ride);
        assertTrue(rider.getRideHistory().contains(ride), "Rider should track rides attached through addRide");
    }

    @Test
    void acceptingRideRequiresDriverObject() {
        Rider rider = new Rider("r-2", "Rami Rider", "rami@example.com", "secret");
        Ride ride = new Ride(rider, "3000", "3182", new BigDecimal("30.00"));
        Driver driver = new Driver("d-1", "Dana Driver", "dana@example.com", "secret");

        ride.acceptRide(driver);

        assertSame(driver, ride.getDriver(), "Ride should keep the assigned Driver object");
        assertEquals("d-1", ride.getDriverId());
        assertEquals(RideStatus.ACCEPTED, ride.getStatus());
    }

    @Test
    void riderAddRideValidatesOwnership() {
        Rider owner = new Rider("r-owner", "Owner", "owner@example.com", "secret");
        Ride ownedRide = new Ride(owner, "3000", "3141", new BigDecimal("40.00"));

        Rider outsider = new Rider("r-outsider", "Outsider", "outsider@example.com", "secret");
        Ride outsiderRide = new Ride(outsider, "3000", "3141", new BigDecimal("40.00"));

        assertThrows(IllegalArgumentException.class, () -> owner.addRide(outsiderRide),
            "Rider.addRide should reject rides belonging to another rider");
        assertDoesNotThrow(() -> owner.addRide(ownedRide));
    }

    @Test
    void rideAvailabilityChecksRejectDriverSelfAssignment() {
        Rider rider = new Rider("r-self", "Same Person", "same@example.com", "secret");
        Ride ride = new Ride(rider, "3000", "3141", new BigDecimal("25.00"));

        assertFalse(ride.canBeAcceptedBy("r-self", Collections.emptyList()),
            "Driver cannot accept a ride if they are the rider");
        assertTrue(ride.canBeAcceptedBy("different-driver", Collections.emptyList()),
            "Non rider driver should be able to accept when availability unrestricted");
    }
}
