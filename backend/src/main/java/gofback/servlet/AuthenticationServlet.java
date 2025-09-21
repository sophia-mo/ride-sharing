package gofback.servlet;

import gofback.datasource.UserDataMapper;
import gofback.datasource.RiderDataMapper;
import gofback.datasource.DriverDataMapper;
import gofback.domain.User;
import gofback.domain.Rider;
import gofback.domain.Driver;
import gofback.security.UserDetailServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.UUID;

/**
 * Servlet for handling authentication operations.
 * Provides REST-like API endpoints for login, logout, and registration.
 */
@WebServlet("/api/auth/*")
public class AuthenticationServlet extends HttpServlet {

    private UserDataMapper userDAO;
    private RiderDataMapper riderDAO;
    private DriverDataMapper driverDAO;
    private PasswordEncoder passwordEncoder;
    private UserDetailServiceImpl userDetailsService;
    private AuthenticationManager authenticationManager;

    @Override
    public void init() throws ServletException {
        super.init();
        this.userDAO = new UserDataMapper();
        this.riderDAO = new RiderDataMapper();
        this.driverDAO = new DriverDataMapper();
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

            // Set authenticated result in security context
            SecurityContextHolder.getContext().setAuthentication(authResult);

            // Store security context in session
            HttpSession session = request.getSession(true);
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                               SecurityContextHolder.getContext());

            // Debug logging for login
            System.out.println("✅ Login successful:");
            System.out.println("  - Session ID: " + session.getId());
            System.out.println("  - Session new: " + session.isNew());
            System.out.println("  - Max inactive interval: " + session.getMaxInactiveInterval());

            // Get user details from the authenticated result
            UserDetailServiceImpl.CustomUserPrincipal userPrincipal =
                (UserDetailServiceImpl.CustomUserPrincipal) authResult.getPrincipal();
            User user = userPrincipal.getUser();

            System.out.println("  - User email: " + user.getEmail());
            System.out.println("  - User role: " + user.getRole());

            // Return success response with user info
            sendSuccessResponse(response, 200, createUserResponse(user), "Login successful");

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
            if (userDAO.existsByEmail(email.trim())) {
                sendErrorResponse(response, 409, "User with this email already exists");
                return;
            }

            // Create new user
            String userId = UUID.randomUUID().toString();
            String hashedPassword = passwordEncoder.encode(password);

            User newUser = new User(userId, name.trim(), email.trim(), hashedPassword, role);
            boolean userCreated = false;

            // Create user record based on role using appropriate DAO
            if ("RIDER".equals(role)) {
                // Create rider record (this creates both app_user and rider records)
                Rider newRider = new Rider(userId, name.trim(), email.trim(), hashedPassword);
                userCreated = riderDAO.saveRiderWithUserData(userId, name.trim(), email.trim(), hashedPassword, newRider);
            } else if ("DRIVER".equals(role)) {
                // Create driver record (this creates both app_user and driver records)
                Driver newDriver = new Driver(userId, name.trim(), email.trim(), hashedPassword);
                userCreated = driverDAO.saveDriverWithUserData(userId, name.trim(), email.trim(), hashedPassword, newDriver);
            } else {
                // For other roles, use UserDAO
                userCreated = userDAO.save(newUser);
            }

            if (userCreated) {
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
     */
    private void handleLogout(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        try {
            // Clear security context
            SecurityContextHolder.clearContext();

            // Invalidate session
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }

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
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();

            if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
                sendErrorResponse(response, 401, "Not authenticated");
                return;
            }

            String email = auth.getName();
            User user = userDAO.findByEmail(email);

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
            // Check if session exists and what's stored in it
            HttpSession session = request.getSession(false);
            System.out.println("🔍 Auth Status Check:");
            System.out.println("  - Session ID: " + (session != null ? session.getId() : "none"));
            System.out.println("  - Session exists: " + (session != null));

            if (session != null) {
                Object storedContext = session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                System.out.println("  - Stored context in session: " + (storedContext != null));

                if (storedContext != null) {
                    System.out.println("  - Stored context type: " + storedContext.getClass().getSimpleName());
                    // Try to manually restore context for debugging
                    SecurityContextHolder.setContext((org.springframework.security.core.context.SecurityContext) storedContext);
                }
            }

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean isAuthenticated = auth != null && auth.isAuthenticated() &&
                                    !"anonymousUser".equals(auth.getPrincipal());

            System.out.println("  - Auth object: " + (auth != null ? auth.getClass().getSimpleName() : "null"));
            System.out.println("  - Principal: " + (auth != null ? auth.getPrincipal() : "null"));
            System.out.println("  - Is Authenticated: " + isAuthenticated);

            String statusData = String.format("{\"authenticated\":%b}", isAuthenticated);
            sendRawSuccessResponse(response, 200, statusData, "Status retrieved");

        } catch (Exception e) {
            System.err.println("❌ Auth status check failed: " + e.getMessage());
            sendErrorResponse(response, 500, "Failed to get status: " + e.getMessage());
        }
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