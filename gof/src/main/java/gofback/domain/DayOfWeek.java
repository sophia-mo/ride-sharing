package gofback.domain;

/**
 * Enum representing days of the week for driver availability scheduling.
 * Part 1B - Domain Model Pattern implementation
 */
public enum DayOfWeek {
    MONDAY("Monday"),
    TUESDAY("Tuesday"),
    WEDNESDAY("Wednesday"),
    THURSDAY("Thursday"),
    FRIDAY("Friday"),
    SATURDAY("Saturday"),
    SUNDAY("Sunday");

    private final String displayName;

    DayOfWeek(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static DayOfWeek fromString(String dayString) {
        for (DayOfWeek day : values()) {
            if (day.displayName.equalsIgnoreCase(dayString) || day.name().equalsIgnoreCase(dayString)) {
                return day;
            }
        }
        throw new IllegalArgumentException("Invalid day of week: " + dayString);
    }

    @Override
    public String toString() {
        return displayName;
    }
}