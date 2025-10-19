package gofback.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Enum representing the various states a ride can be in.
 * Includes business logic for valid state transitions.
 */
public enum RideStatus {
    REQUESTED("Requested"),
    ACCEPTED("Accepted"),
    ENROUTE("En Route"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String displayName;

    RideStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Business logic: Check if this status can transition to another status
     */
    public boolean canTransitionTo(RideStatus newStatus) {
        return getValidTransitions().get(this).contains(newStatus);
    }

    /**
     * Business logic: Get all valid next states from current state
     */
    public List<RideStatus> getValidNextStates() {
        return getValidTransitions().get(this);
    }

    /**
     * Business rule: Define valid state transitions
     * REQUESTED -> ACCEPTED, CANCELLED
     * ACCEPTED -> ENROUTE, CANCELLED
     * ENROUTE -> COMPLETED
     * No transitions from COMPLETED or CANCELLED
     */
    private static Map<RideStatus, List<RideStatus>> getValidTransitions() {
        return Map.of(
            REQUESTED, Arrays.asList(ACCEPTED, CANCELLED),
            ACCEPTED, Arrays.asList(ENROUTE, CANCELLED),
            ENROUTE, Arrays.asList(COMPLETED),
            COMPLETED, Arrays.asList(), // Terminal state
            CANCELLED, Arrays.asList()  // Terminal state
        );
    }

    /**
     * Validate a state transition and throw exception if invalid
     */
    public void validateTransition(RideStatus newStatus) {
        if (!canTransitionTo(newStatus)) {
            throw new IllegalStateException(
                String.format("Invalid state transition from %s to %s", this, newStatus)
            );
        }
    }

    public static RideStatus fromString(String statusString) {
        for (RideStatus status : values()) {
            if (status.name().equalsIgnoreCase(statusString) ||
                status.displayName.equalsIgnoreCase(statusString)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid ride status: " + statusString);
    }

    @Override
    public String toString() {
        return displayName;
    }
}