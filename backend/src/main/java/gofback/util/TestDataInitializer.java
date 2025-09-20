package gofback.util;

import gofback.datasource.UserDAO;
import gofback.domain.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

/**
 * Utility class to initialize test data for authentication testing.
 * Creates sample users with encrypted passwords.
 */
public class TestDataInitializer {

    private static final UserDAO userDAO = new UserDAO();
    private static final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public static void main(String[] args) {
        try {
            // Load database configuration
            io.github.cdimascio.dotenv.Dotenv dotenv = io.github.cdimascio.dotenv.Dotenv.configure()
                .directory("../")
                .filename(".env")
                .ignoreIfMissing()
                .load();

            // Set environment variables (with null checks)
            System.setProperty("ENVIRONMENT", "development");
            if (dotenv.get("DB_URL") != null) System.setProperty("DB_URL", dotenv.get("DB_URL"));
            if (dotenv.get("DB_USERNAME") != null) System.setProperty("DB_USERNAME", dotenv.get("DB_USERNAME"));
            if (dotenv.get("DB_PASSWORD") != null) System.setProperty("DB_PASSWORD", dotenv.get("DB_PASSWORD"));
            if (dotenv.get("DB_SCHEMA") != null) System.setProperty("DB_SCHEMA", dotenv.get("DB_SCHEMA"));
            if (dotenv.get("DB_SSL") != null) System.setProperty("DB_SSL", dotenv.get("DB_SSL"));
            if (dotenv.get("DB_SSLMODE") != null) System.setProperty("DB_SSLMODE", dotenv.get("DB_SSLMODE"));

            System.out.println("Initializing test users...");

            createTestUsers();

            System.out.println("Test users created successfully!");
            System.out.println("\nTest login credentials:");
            System.out.println("Admin: admin@test.com / admin123");
            System.out.println("Rider: rider@test.com / rider123");
            System.out.println("Driver: driver@test.com / driver123");

        } catch (Exception e) {
            System.err.println("Failed to initialize test data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void createTestUsers() {
        // Create admin user
        createUserIfNotExists("admin@test.com", "Admin User", "admin123", "ADMIN");

        // Create rider user
        createUserIfNotExists("rider@test.com", "Test Rider", "rider123", "RIDER");

        // Create driver user
        createUserIfNotExists("driver@test.com", "Test Driver", "driver123", "DRIVER");

        // Create additional users for testing
        createUserIfNotExists("john.doe@test.com", "John Doe", "password123", "RIDER");
        createUserIfNotExists("jane.driver@test.com", "Jane Driver", "password123", "DRIVER");
    }

    private static void createUserIfNotExists(String email, String name, String password, String role) {
        try {
            // Check if user already exists
            if (userDAO.existsByEmail(email)) {
                System.out.println("User with email " + email + " already exists, skipping...");
                return;
            }

            // Create new user
            String userId = UUID.randomUUID().toString();
            String hashedPassword = passwordEncoder.encode(password);

            User user = new User(userId, name, email, hashedPassword, role);

            if (userDAO.save(user)) {
                System.out.println("Created user: " + name + " (" + email + ") with role " + role);
            } else {
                System.err.println("Failed to create user: " + name);
            }

        } catch (Exception e) {
            System.err.println("Error creating user " + email + ": " + e.getMessage());
        }
    }
}