package gofback.servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

import gofback.domain.DriverAvailability;
import gofback.service.DriverAvailabilityService;
import gofback.service.ServiceResult;
import gofback.security.UserDetailServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

/**
 * Servlet for handling Driver Availability operations.
 * Supports both web interface and REST API calls
 */
@WebServlet("/api/driver-availability")
public class DriverAvailabilityServlet extends HttpServlet {
    
    private DriverAvailabilityService availabilityService;
    
    @Override
    public void init() throws ServletException {
        super.init();
        this.availabilityService = new DriverAvailabilityService();
    }

    /**
     * Check if user is authenticated and has DRIVER role
     * @param request HTTP request
     * @param response HTTP response
     * @return true if authenticated DRIVER, false otherwise
     */
    private boolean checkDriverAuthentication(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        // Get session and security context
        HttpSession session = request.getSession(false);
        if (session == null) {
            sendErrorResponse(response, 401, "Authentication required");
            return false;
        }

        SecurityContext securityContext = (SecurityContext) session.getAttribute(
            HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);

        if (securityContext == null) {
            sendErrorResponse(response, 401, "Authentication required");
            return false;
        }

        Authentication auth = securityContext.getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            sendErrorResponse(response, 401, "Authentication required");
            return false;
        }

        // Check if user has DRIVER role
        boolean hasDriverRole = auth.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_DRIVER".equals(authority.getAuthority()));

        if (!hasDriverRole) {
            sendErrorResponse(response, 403, "Driver role required");
            return false;
        }

        return true;
    }

    /**
     * Handle OPTIONS requests for CORS preflight
     */
    @Override
    protected void doOptions(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        // Set CORS headers for preflight
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");
        response.setHeader("Access-Control-Allow-Credentials", "true");
        response.setHeader("Access-Control-Max-Age", "3600");
        
        // Return 200 OK for preflight
        response.setStatus(HttpServletResponse.SC_OK);
    }

    /**
     * Handle GET requests - retrieve availability
     * Query parameters:
     * - driverId: required
     * - action: optional (validate, list) default: list
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // Check authentication and authorization
        if (!checkDriverAuthentication(request, response)) {
            return;
        }

        String driverId = request.getParameter("driverId");
        String action = request.getParameter("action");
        
        if (driverId == null || driverId.trim().isEmpty()) {
            sendErrorResponse(response, 400, "Driver ID is required");
            return;
        }
        
        try {
            if ("validate".equals(action)) {
                handleValidateSchedule(response, driverId);
            } else {
                handleListAvailabilities(response, driverId);
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    /**
     * Handle POST requests - create new availability
     * JSON body or form parameters:
     * - driverId: required
     * - dayOfWeek: required
     * - startTime: required (HH:mm format)
     * - endTime: required (HH:mm format)
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // Check authentication and authorization
        if (!checkDriverAuthentication(request, response)) {
            return;
        }

        String driverId = request.getParameter("driverId");
        String dayOfWeek = request.getParameter("dayOfWeek");
        String startTime = request.getParameter("startTime");
        String endTime = request.getParameter("endTime");
        
        if (driverId == null || dayOfWeek == null || startTime == null || endTime == null) {
            sendErrorResponse(response, 400, "All fields are required: driverId, dayOfWeek, startTime, endTime");
            return;
        }
        
        try {
            ServiceResult<DriverAvailability> result = availabilityService.setDriverAvailability(
                driverId, dayOfWeek, startTime, endTime);
            
            if (result.isSuccess()) {
                sendSuccessResponse(response, 201, result.getData(), result.getMessage());
            } else {
                sendErrorResponse(response, 400, result.getMessage());
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    /**
     * Handle PUT requests - update existing availability
     * Query parameters:
     * - availabilityId: required
     * Form parameters:
     * - dayOfWeek: required
     * - startTime: required
     * - endTime: required
     */
    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // Check authentication and authorization
        if (!checkDriverAuthentication(request, response)) {
            return;
        }

        String availabilityId = request.getParameter("availabilityId");
        String dayOfWeek = request.getParameter("dayOfWeek");
        String startTime = request.getParameter("startTime");
        String endTime = request.getParameter("endTime");
        
        if (availabilityId == null || dayOfWeek == null || startTime == null || endTime == null) {
            sendErrorResponse(response, 400, "All fields are required: availabilityId, dayOfWeek, startTime, endTime");
            return;
        }
        
        try {
            ServiceResult<DriverAvailability> result = availabilityService.updateDriverAvailability(
                availabilityId, dayOfWeek, startTime, endTime);
            
            if (result.isSuccess()) {
                sendSuccessResponse(response, 200, result.getData(), result.getMessage());
            } else {
                sendErrorResponse(response, 400, result.getMessage());
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    /**
     * Handle DELETE requests - delete availability
     * Query parameters:
     * - availabilityId: required for single delete
     * - driverId: required for delete all
     * - action: "clear-all" to delete all for driver
     */
    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // Check authentication and authorization
        if (!checkDriverAuthentication(request, response)) {
            return;
        }
        
        String availabilityId = request.getParameter("availabilityId");
        String driverId = request.getParameter("driverId");
        String action = request.getParameter("action");
        
        try {
            if ("clear-all".equals(action) && driverId != null) {
                ServiceResult<String> result = availabilityService.clearAllDriverAvailabilities(driverId);
                if (result.isSuccess()) {
                    sendSuccessResponse(response, 200, null, result.getMessage());
                } else {
                    sendErrorResponse(response, 400, result.getMessage());
                }
            } else if (availabilityId != null) {
                ServiceResult<String> result = availabilityService.deleteDriverAvailability(availabilityId);
                if (result.isSuccess()) {
                    sendSuccessResponse(response, 200, null, result.getMessage());
                } else {
                    sendErrorResponse(response, 400, result.getMessage());
                }
            } else {
                sendErrorResponse(response, 400, "Either availabilityId or driverId with action=clear-all is required");
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void handleListAvailabilities(HttpServletResponse response, String driverId) throws IOException {
        ServiceResult<List<DriverAvailability>> result = availabilityService.getDriverAvailabilities(driverId);
        
        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    private void handleValidateSchedule(HttpServletResponse response, String driverId) throws IOException {
        ServiceResult<String> result = availabilityService.validateAvailabilitySchedule(driverId);
        
        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    private void sendSuccessResponse(HttpServletResponse response, int status, Object data, String message) throws IOException {
        response.setStatus(status);
        PrintWriter out = response.getWriter();
        
        out.print("{");
        out.print("\"success\": true,");
        out.print("\"message\": \"" + escapeJson(message) + "\"");
        
        if (data != null) {
            out.print(",\"data\": ");
            if (data instanceof List) {
                List<?> list = (List<?>) data;
                out.print("[");
                for (int i = 0; i < list.size(); i++) {
                    if (i > 0) out.print(",");
                    out.print(objectToJson(list.get(i)));
                }
                out.print("]");
            } else {
                out.print(objectToJson(data));
            }
        }
        
        out.print("}");
        out.flush();
    }

    private void sendErrorResponse(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        PrintWriter out = response.getWriter();
        
        out.print("{");
        out.print("\"success\": false,");
        out.print("\"error\": \"" + escapeJson(message) + "\"");
        out.print("}");
        out.flush();
    }

    private String objectToJson(Object obj) {
        if (obj instanceof DriverAvailability) {
            DriverAvailability availability = (DriverAvailability) obj;
            return String.format(
                "{\"id\":\"%s\",\"driverId\":\"%s\",\"dayOfWeek\":\"%s\",\"startTime\":\"%s\",\"endTime\":\"%s\",\"durationHours\":%.1f}",
                escapeJson(availability.getId()),
                escapeJson(availability.getDriverId()),
                escapeJson(availability.getDayOfWeek().toString()),
                escapeJson(availability.getStartTime()),
                escapeJson(availability.getEndTime()),
                availability.getDurationHours()
            );
        }
        return "\"" + escapeJson(obj.toString()) + "\"";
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