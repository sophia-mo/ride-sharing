package gofback.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

/**
 * Simple test servlet to verify frontend-backend connection
 * without requiring database or full Spring Security setup.
 */
@WebServlet("/api/test/*")
public class TestAuthServlet extends HttpServlet {

    @Override
    protected void doOptions(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Set CORS headers
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");
        response.setHeader("Access-Control-Allow-Credentials", "true");
        response.setHeader("Access-Control-Max-Age", "3600");
        response.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String pathInfo = request.getPathInfo();
        if (pathInfo == null) pathInfo = "/status";

        try {
            switch (pathInfo) {
                case "/status":
                    handleStatus(request, response);
                    break;
                case "/ping":
                    handlePing(request, response);
                    break;
                default:
                    sendErrorResponse(response, 404, "Endpoint not found");
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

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
                    handleTestLogin(request, response);
                    break;
                case "/register":
                    handleTestRegister(request, response);
                    break;
                default:
                    sendErrorResponse(response, 404, "Endpoint not found");
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void handleStatus(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        sendSuccessResponse(response, 200, "{\"connected\":true,\"server\":\"running\"}", "Server is running");
    }

    private void handlePing(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        sendSuccessResponse(response, 200, "\"pong\"", "Ping successful");
    }

    private void handleTestLogin(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        if (email == null || password == null) {
            sendErrorResponse(response, 400, "Email and password are required");
            return;
        }

        // Simple test logic - accept specific test credentials
        if (("test@test.com".equals(email) && "test123".equals(password)) ||
            ("rider@test.com".equals(email) && "rider123".equals(password)) ||
            ("driver@test.com".equals(email) && "driver123".equals(password)) ||
            ("admin@test.com".equals(email) && "admin123".equals(password))) {

            // Determine role based on email
            String role = "RIDER";
            if (email.startsWith("driver")) role = "DRIVER";
            else if (email.startsWith("admin")) role = "ADMIN";

            String userData = String.format(
                "{\"id\":\"%s\",\"name\":\"%s\",\"email\":\"%s\",\"role\":\"%s\"}",
                "test-" + System.currentTimeMillis(),
                "Test " + role.toLowerCase(),
                email,
                role
            );

            sendSuccessResponse(response, 200, userData, "Login successful");
        } else {
            sendErrorResponse(response, 401, "Invalid email or password");
        }
    }

    private void handleTestRegister(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String name = request.getParameter("name");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String role = request.getParameter("role");

        if (name == null || email == null || password == null) {
            sendErrorResponse(response, 400, "Name, email, and password are required");
            return;
        }

        if (role == null) role = "RIDER";

        String userData = String.format(
            "{\"id\":\"%s\",\"name\":\"%s\",\"email\":\"%s\",\"role\":\"%s\"}",
            "new-" + System.currentTimeMillis(),
            name,
            email,
            role.toUpperCase()
        );

        sendSuccessResponse(response, 201, userData, "Registration successful");
    }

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

    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
}