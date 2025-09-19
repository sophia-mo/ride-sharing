package gofback.utils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Utility to add missing postcode 5000 (Adelaide CBD) to the database
 */
public class AddMissingPostcode5000 {

    private static final String DB_URL = "jdbc:postgresql://ep-red-sound-a5q4jlut-pooler.us-east-2.aws.neon.tech/gof_ride_share";
    private static final String DB_USER = "gof_ride_share_owner";
    private static final String DB_PASSWORD = "YQbRa3xIRUqh";

    public static void main(String[] args) {
        try {
            addMissingPostcode();
            System.out.println("Successfully added postcode 5000 (Adelaide CBD)");
        } catch (Exception e) {
            System.err.println("Error adding postcode: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void addMissingPostcode() throws SQLException {
        String sql = "INSERT INTO postcode (code, area) VALUES (?, ?) ON CONFLICT (code) DO NOTHING";

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Add Adelaide CBD
            stmt.setString(1, "5000");
            stmt.setString(2, "Adelaide CBD");
            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                System.out.println("Added postcode 5000 - Adelaide CBD");
            } else {
                System.out.println("Postcode 5000 already exists");
            }
        }
    }
}