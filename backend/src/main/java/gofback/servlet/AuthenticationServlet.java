package gofback.servlet;

import gofback.datasource.UserDataMapper;
import gofback.datasource.RiderDataMapper;
import gofback.datasource.DriverDataMapper;
import gofback.datasource.WalletDataMapper;
import gofback.domain.User;
import gofback.domain.Rider;
import gofback.domain.Driver;
import gofback.security.UserDetailServiceImpl;
import gofback.security.JwtUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Servlet for handling authentication operations (Authentication Enforcer).
 * Provides REST-like API endpoints for login, logout, and registration.
 * Uses stateless JWT authentication.
 */
@WebServlet("/api/auth/*")
public class AuthenticationServlet extends HttpServlet {

    private UserDataMapper userDataMapper;
    private RiderDataMapper riderDataMapper;
    private DriverDataMapper driverDataMapper;
    private WalletDataMapper walletDataMapper;
    private PasswordEncoder passwordEncoder;
    private UserDetailServiceImpl userDetailsService;
    private AuthenticationManager authenticationManager;

    @Override
    public void init() throws ServletException {
        super.init();
        this.userDataMapper = new UserDataMapper();
        this.riderDataMapper = new RiderDataMapper();
        this.driverDataMapper = new DriverDataMapper();
        this.walletDataMapper = new WalletDataMapper();
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.userDetailsService = new UserDetailServiceImpl();

        // Initialize authentication manager with proper configuration
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        this.authenticationManager = authProvider::authenticate;
    }

    /**
     * Handle OPTIONS requests for CORS preflight
     * CORS headers are handled by CorsFilter
     */
    @Override
    protected void doOptions(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // CORS headers are handled by CorsFilter
        response.setStatus(HttpServletResponse.SC_OK);
    }

    /**
     * Handle GET requests
     * - /api/auth/user : Get current authenticated user info
     * - /api/auth/status : Get authentication status
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String pathInfo = request.getPathInfo();
        if (pathInfo == null) {
            sendErrorResponse(response, 400, "Invalid endpoint");
            return;
        }

        try {
            switch (pathInfo) {
                case "/user":
                    handleGetCurrentUser(request, response);
                    break;
                case "/status":
                    handleGetAuthStatus(request, response);
                    break;
                default:
                    sendErrorResponse(response, 404, "Endpoint not found");
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    /**
     * Handle POST requests
     * - /api/auth/login : User login
     * - /api/auth/register : User registration
     * - /api/auth/logout : User logout
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String pathInfo = request.getPathInfo();
        if (pathInfo == null) {
            sendErrorResponse(response, 400, "Invalid endpoint");
            return;
        }

        try {
            switch (pathInfo) {
                case "/login":
                    handleLogin(request, response);
                    break;
                case "/register":
                    handleRegister(request, response);
                    break;
                case "/logout":
                    handleLogout(request, response);
                    break;
                default:
                    sendErrorResponse(response, 404, "Endpoint not found");
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    /**
     * Handle user login
     */
    private void handleLogin(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        if (email == null || password == null || email.trim().isEmpty() || password.trim().isEmpty()) {
            sendErrorResponse(response, 400, "Email and password are required");
            return;
        }

        try {
            // Create authentication request with email and password
            Authentication authRequest = new UsernamePasswordAuthenticationToken(email.trim(), password);

            // Authenticate using Spring Security's AuthenticationManager
            Authentication authResult = authenticationManager.authenticate(authRequest);

            // Get user details from the authenticated result
            UserDetailServiceImpl.CustomUserPrincipal userPrincipal =
                (UserDetailServiceImpl.CustomUserPrincipal) authResult.getPrincipal();
            User user = userPrincipal.getUser();

            // Generate JWT token
            String token = JwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());

            // Return success response with user info and JWT token
            sendSuccessResponseWithToken(response, 200, createUserResponse(user), token, "Login successful");

        } catch (Exception e) {
            // Authentication failed - this covers invalid credentials and other auth errors
            sendErrorResponse(response, 401, "Invalid email or password");
        }
    }

    /**
     * Handle user registration
     */
    private void handleRegister(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String name = request.getParameter("name");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String role = request.getParameter("role");

        if (name == null || email == null || password == null ||
            name.trim().isEmpty() || email.trim().isEmpty() || password.trim().isEmpty()) {
            sendErrorResponse(response, 400, "Name, email, and password are required");
            return;
        }

        // Default role to RIDER if not specified
        if (role == null || role.trim().isEmpty()) {
            role = "RIDER";
        }

        // Validate role
        if (!role.equals("RIDER") && !role.equals("DRIVER")) {
            sendErrorResponse(response, 400, "Invalid role. Must be RIDER or DRIVER");
            return;
        }

        try {
            // Check if user already exists
            if (userDataMapper.existsByEmail(email.trim())) {
                sendErrorResponse(response, 409, "User with this email already exists");
                return;
            }

            // Create new user
            String userId = UUID.randomUUID().toString();
            String hashedPassword = passwordEncoder.encode(password);

            User newUser = new User(userId, name.trim(), email.trim(), hashedPassword, role);
            boolean userCreated = false;

            // Create user record based on role using appropriate DataMapper
            if ("RIDER".equals(role)) {
                // Create rider record (this creates both app_user and rider records)
                Rider newRider = new Rider(userId, name.trim(), email.trim(), hashedPassword);
                userCreated = riderDataMapper.saveRiderWithUserData(userId, name.trim(), email.trim(), hashedPassword, newRider);
            } else if ("DRIVER".equals(role)) {
                // Create driver record (this creates both app_user and driver records)
                Driver newDriver = new Driver(userId, name.trim(), email.trim(), hashedPassword);
                userCreated = driverDataMapper.saveDriverWithUserData(userId, name.trim(), email.trim(), hashedPassword, newDriver);
            } else {
                // For other roles, use UserDataMapper
                userCreated = userDataMapper.save(newUser);
            }

            if (userCreated) {
                // Create wallet for new user with initial balance of AUD 100.00
                try {
                    boolean walletCreated = walletDataMapper.createWalletForUser(
                        userId,
                        new BigDecimal("1000.00"),
                        "AUD"
                    );

                    if (!walletCreated) {
                        // Log warning but don't fail registration if wallet creation fails
                        System.err.println("Warning: Failed to create wallet for user " + userId);
                    }
                } catch (Exception e) {
                    // Log warning but don't fail registration if wallet creation fails
                    System.err.println("Warning: Error creating wallet for user " + userId + ": " + e.getMessage());
                }

                sendSuccessResponse(response, 201, createUserResponse(newUser), "User registered successfully");
            } else {
                sendErrorResponse(response, 500, "Failed to register user");
            }

        } catch (Exception e) {
            sendErrorResponse(response, 500, "Registration failed: " + e.getMessage());
        }
    }

    /**
     * Handle user logout
     * Note: With JWT, logout is mainly handled client-side by removing the token
     */
    private void handleLogout(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        try {
            // For JWT-based authentication, logout is primarily client-side
            // We could implement token blacklisting here if needed for enhanced security
            sendSuccessResponse(response, 200, null, "Logout successful");

        } catch (Exception e) {
            sendErrorResponse(response, 500, "Logout failed: " + e.getMessage());
        }
    }

    /**
     * Get current authenticated user
     */
    private void handleGetCurrentUser(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        try {
            // Extract JWT token from Authorization header
            String token = JwtUtil.extractTokenFromRequest(request);

            if (token == null) {
                sendErrorResponse(response, 401, "Authentication required - JWT token missing");
                return;
            }

            // Validate JWT token
            if (!JwtUtil.validateToken(token)) {
                sendErrorResponse(response, 401, "Authentication required - Invalid JWT token");
                return;
            }

            // Extract user ID from JWT token
            String userId = JwtUtil.extractUserId(token);
            User user = userDataMapper.findById(userId);

            if (user != null) {
                sendSuccessResponse(response, 200, createUserResponse(user), "User retrieved successfully");
            } else {
                sendErrorResponse(response, 404, "User not found");
            }

        } catch (Exception e) {
            sendErrorResponse(response, 500, "Failed to get user: " + e.getMessage());
        }
    }

    /**
     * Get authentication status
     */
    private void handleGetAuthStatus(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        try {
            // Extract JWT token from request
            String token = JwtUtil.extractTokenFromRequest(request);
            boolean isAuthenticated = false;

            if (token != null && JwtUtil.validateToken(token)) {
                isAuthenticated = true;
            }

            String statusData = String.format("{\"authenticated\":%b}", isAuthenticated);
            sendRawSuccessResponse(response, 200, statusData, "Status retrieved");

        } catch (Exception e) {
            sendErrorResponse(response, 500, "Failed to get status: " + e.getMessage());
        }
    }

    /**
     * Send success response with JWT token
     */
    private void sendSuccessResponseWithToken(HttpServletResponse response, int status, String data, String token, String message)
            throws IOException {
        response.setStatus(status);
        PrintWriter out = response.getWriter();

        out.print("{");
        out.print("\"success\": true,");
        out.print("\"message\": \"" + escapeJson(message) + "\",");
        out.print("\"token\": \"" + escapeJson(token) + "\"");

        if (data != null) {
            out.print(",\"data\": " + data);
        }

        out.print("}");
        out.flush();
    }

    /**
     * Create user response object (without sensitive data)
     */
    private String createUserResponse(User user) {
        return String.format(
            "{\"id\":\"%s\",\"name\":\"%s\",\"email\":\"%s\",\"role\":\"%s\"}",
            escapeJson(user.getId()),
            escapeJson(user.getName()),
            escapeJson(user.getEmail()),
            escapeJson(user.getRole())
        );
    }

    /**
     * Send success response with data
     */
    private void sendSuccessResponse(HttpServletResponse response, int status, String data, String message)
            throws IOException {
        response.setStatus(status);
        PrintWriter out = response.getWriter();

        out.print("{");
        out.print("\"success\": true,");
        out.print("\"message\": \"" + escapeJson(message) + "\"");

        if (data != null) {
            out.print(",\"data\": " + data);
        }

        out.print("}");
        out.flush();
    }

    /**
     * Send raw success response (data already formatted as JSON)
     */
    private void sendRawSuccessResponse(HttpServletResponse response, int status, String jsonData, String message)
            throws IOException {
        response.setStatus(status);
        PrintWriter out = response.getWriter();

        out.print("{");
        out.print("\"success\": true,");
        out.print("\"message\": \"" + escapeJson(message) + "\",");
        out.print("\"data\": " + jsonData);
        out.print("}");
        out.flush();
    }

    /**
     * Send error response
     */
    private void sendErrorResponse(HttpServletResponse response, int status, String message)
            throws IOException {
        response.setStatus(status);
        PrintWriter out = response.getWriter();

        out.print("{");
        out.print("\"success\": false,");
        out.print("\"error\": \"" + escapeJson(message) + "\"");
        out.print("}");
        out.flush();
    }

    /**
     * Escape JSON special characters
     */
    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
}