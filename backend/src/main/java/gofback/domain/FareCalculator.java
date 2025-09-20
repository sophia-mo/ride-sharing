package gofback.domain;

import gofback.jdbc.Connector;
import java.math.BigDecimal;
import java.sql.*;

/**
 * Domain Service for calculating ride fares based on zone-based pricing model.
 * Implements business rules for fare calculation.
 */
public class FareCalculator {

    // Business constants for fare calculation
    private static final String AIRPORT_POSTCODE = "3045";
    private static final BigDecimal AIRPORT_FARE = new BigDecimal("60.00");
    private static final BigDecimal INTERSTATE_FARE = new BigDecimal("500.00");
    private static final BigDecimal REGIONAL_FARE = new BigDecimal("220.00");
    private static final BigDecimal METRO_FARE = new BigDecimal("40.00");

    // Zone definitions
    private static final int METRO_MIN_POSTCODE = 3000;
    private static final int METRO_MAX_POSTCODE = 3299;
    private static final int VICTORIAN_MIN_POSTCODE = 3000;
    private static final int VICTORIAN_MAX_POSTCODE = 3999;

    /**
     * Calculate fare based on pickup and destination postcodes.
     * Business rules applied in order of priority:
     * 1. Airport Fare (highest priority)
     * 2. Interstate Fare
     * 3. Regional Fare
     * 4. Metro Fare (default)
     */
    public BigDecimal calculateFare(String pickupPostcode, String destinationPostcode) {
        validatePostcode(pickupPostcode);
        validatePostcode(destinationPostcode);

        // Ensure postcodes exist in database
        ensurePostcodeExists(pickupPostcode);
        ensurePostcodeExists(destinationPostcode);

        // Rule 1: Airport fare (highest priority)
        // If either pickup or destination is Melbourne Airport (3045)
        if (isAirportTrip(pickupPostcode, destinationPostcode)) {
            return AIRPORT_FARE;
        }

        // Rule 2: Interstate fare
        // If either pickup or destination is outside Victoria (non-3xxx)
        if (isInterstateTrip(pickupPostcode, destinationPostcode)) {
            return INTERSTATE_FARE;
        }

        // Rule 3: Regional fare
        // If trip is not Airport/Interstate and either location is Regional Victoria
        if (isRegionalTrip(pickupPostcode, destinationPostcode)) {
            return REGIONAL_FARE;
        }

        // Rule 4: Metro fare (default)
        // Metro Melbourne (3000-3299 inclusive)
        return METRO_FARE;
    }

    /**
     * Business logic: Check if trip involves Melbourne Airport
     */
    private boolean isAirportTrip(String pickup, String destination) {
        return AIRPORT_POSTCODE.equals(pickup) || AIRPORT_POSTCODE.equals(destination);
    }

    /**
     * Business logic: Check if trip is interstate (outside Victoria)
     */
    private boolean isInterstateTrip(String pickup, String destination) {
        return !isVictorianPostcode(pickup) || !isVictorianPostcode(destination);
    }

    /**
     * Business logic: Check if trip involves Regional Victoria
     */
    private boolean isRegionalTrip(String pickup, String destination) {
        return isVictorianRegional(pickup) || isVictorianRegional(destination);
    }

    /**
     * Business logic: Check if postcode is in Victoria (3xxx range)
     */
    private boolean isVictorianPostcode(String postcode) {
        try {
            int code = Integer.parseInt(postcode);
            return code >= VICTORIAN_MIN_POSTCODE && code <= VICTORIAN_MAX_POSTCODE;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Business logic: Check if postcode is Regional Victoria
     * (Victorian but not Metro Melbourne and not Airport)
     */
    private boolean isVictorianRegional(String postcode) {
        if (!isVictorianPostcode(postcode)) {
            return false;
        }

        // Airport is not considered regional
        if (AIRPORT_POSTCODE.equals(postcode)) {
            return false;
        }

        int code = Integer.parseInt(postcode);
        // Regional = Victorian but not Metro Melbourne (3000-3299)
        return code < METRO_MIN_POSTCODE || code > METRO_MAX_POSTCODE;
    }

    /**
     * Business logic: Check if postcode is Metro Melbourne
     */
    public boolean isMetroMelbourne(String postcode) {
        if (!isVictorianPostcode(postcode)) {
            return false;
        }

        int code = Integer.parseInt(postcode);
        return code >= METRO_MIN_POSTCODE && code <= METRO_MAX_POSTCODE;
    }

    /**
     * Get fare zone description for a given trip
     */
    public String getFareZoneDescription(String pickupPostcode, String destinationPostcode) {
        validatePostcode(pickupPostcode);
        validatePostcode(destinationPostcode);

        if (isAirportTrip(pickupPostcode, destinationPostcode)) {
            return "Airport Zone - Fixed fare to/from Melbourne Airport";
        } else if (isInterstateTrip(pickupPostcode, destinationPostcode)) {
            return "Interstate Zone - Outside Victoria";
        } else if (isRegionalTrip(pickupPostcode, destinationPostcode)) {
            return "Regional Zone - Regional Victoria";
        } else {
            return "Metro Zone - Metropolitan Melbourne";
        }
    }

    /**
     * Validate postcode format (4-digit number)
     */
    private void validatePostcode(String postcode) {
        if (postcode == null || postcode.trim().isEmpty()) {
            throw new IllegalArgumentException("Postcode cannot be null or empty");
        }

        if (!postcode.matches("\\d{4}")) {
            throw new IllegalArgumentException("Invalid postcode format. Must be 4 digits: " + postcode);
        }
    }

    /**
     * Get all fare zones with their prices for display
     */
    public String getFareInformation() {
        return String.format(
            "Fare Zones:\n" +
            "• Airport (3045): %s\n" +
            "• Interstate (non-3xxx): %s\n" +
            "• Regional Victoria (3xxx except Metro): %s\n" +
            "• Metro Melbourne (3000-3299): %s",
            formatCurrency(AIRPORT_FARE),
            formatCurrency(INTERSTATE_FARE),
            formatCurrency(REGIONAL_FARE),
            formatCurrency(METRO_FARE)
        );
    }

    /**
     * Format currency for display
     */
    private String formatCurrency(BigDecimal amount) {
        return String.format("$%.2f", amount);
    }

    // Getters for fare constants (useful for testing)
    public BigDecimal getAirportFare() {
        return AIRPORT_FARE;
    }

    public BigDecimal getInterstateFare() {
        return INTERSTATE_FARE;
    }

    public BigDecimal getRegionalFare() {
        return REGIONAL_FARE;
    }

    public BigDecimal getMetroFare() {
        return METRO_FARE;
    }

    /**
     * Ensure postcode exists in database, create if it doesn't exist
     */
    private void ensurePostcodeExists(String postcode) {
        try (Connection conn = Connector.getConnection()) {
            // Check if postcode already exists
            String checkSql = "SELECT code FROM postcode WHERE code = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setString(1, postcode);
                ResultSet rs = checkStmt.executeQuery();
                if (rs.next()) {
                    return; // Already exists
                }
            }

            // Create new postcode with appropriate area description
            String area = generateAreaDescription(postcode);
            String insertSql = "INSERT INTO postcode (code, area) VALUES (?, ?) ON CONFLICT (code) DO NOTHING";
            try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                insertStmt.setString(1, postcode);
                insertStmt.setString(2, area);
                insertStmt.executeUpdate();
            }

        } catch (Exception e) {
            System.err.println("Error ensuring postcode exists: " + e.getMessage());
            // Continue with fare calculation even if postcode creation fails
        }
    }

    /**
     * Generate area description based on postcode according to fare rules
     */
    private String generateAreaDescription(String postcode) {
        int code = Integer.parseInt(postcode);

        // Airport
        if (code == 3045) {
            return "Melbourne Airport";
        }

        // Interstate (non-3xxx)
        if (code < 3000 || code > 3999) {
            return getStateFromPostcode(postcode) + " (Interstate)";
        }

        // Regional Victoria (3xxx but not Metro Melbourne 3000-3299)
        if (code >= 3300 && code <= 3999) {
            return "Regional Victoria";
        }

        // Metro Melbourne (3000-3299)
        return "Metro Melbourne";
    }

    /**
     * Get state name from postcode first digit
     */
    private String getStateFromPostcode(String postcode) {
        char firstDigit = postcode.charAt(0);
        switch (firstDigit) {
            case '1': case '2': return "NSW";
            case '3': return "VIC";
            case '4': return "QLD";
            case '5': return "SA";
            case '6': case '9': return "WA";
            case '7': return "TAS";
            case '8': return "SA/NT";
            case '0': return "ACT/NT";
            default: return "Unknown";
        }
    }
}