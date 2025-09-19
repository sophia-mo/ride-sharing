package gofback.servlet;

import gofback.domain.Rider;
import gofback.domain.Ride;
import gofback.service.RiderService;
import gofback.service.ServiceResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.util.List;

/**
 * Servlet for handling Rider operations.
 * Provides REST-like API endpoints for rider management.
 */
@WebServlet("/api/riders")
public class RiderServlet extends HttpServlet {

    private RiderService riderService;

    @Override
    public void init() throws ServletException {
        super.init();
        this.riderService = new RiderService();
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
     * Handle GET requests
     * - /api/riders?action=profile&riderId=xxx : Get rider profile
     * - /api/riders?action=history&riderId=xxx : Get rider with ride history
     * - /api/riders?action=all : Get all riders (admin)
     * - /api/riders?action=frequent : Get frequent riders
     * - /api/riders?action=premium : Get premium riders
     * - /api/riders?action=top&limit=10 : Get top spending riders
     * - /api/riders?action=eligibility&riderId=xxx : Check rider eligibility
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");

        if (action == null) {
            sendErrorResponse(response, 400, "Action parameter is required");
            return;
        }

        try {
            switch (action) {
                case "profile":
                    handleGetRiderProfile(request, response);
                    break;
                case "history":
                    handleGetRiderHistory(request, response);
                    break;
                case "all":
                    handleGetAllRiders(request, response);
                    break;
                case "frequent":
                    handleGetFrequentRiders(request, response);
                    break;
                case "premium":
                    handleGetPremiumRiders(request, response);
                    break;
                case "top":
                    handleGetTopSpendingRiders(request, response);
                    break;
                case "eligibility":
                    handleCheckRiderEligibility(request, response);
                    break;
                default:
                    sendErrorResponse(response, 400, "Invalid action: " + action);
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    /**
     * Handle POST requests
     * - /api/riders?action=register : Register a new rider
     *   Parameters: riderId, name, email
     * - /api/riders?action=update : Update rider profile
     *   Parameters: riderId, name (optional), email (optional)
     * - /api/riders?action=process-ride : Process completed ride
     *   Parameters: riderId, fareAmount
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");

        if (action == null) {
            sendErrorResponse(response, 400, "Action parameter is required");
            return;
        }

        try {
            switch (action) {
                case "register":
                    handleRegisterRider(request, response);
                    break;
                case "update":
                    handleUpdateRiderProfile(request, response);
                    break;
                case "process-ride":
                    handleProcessCompletedRide(request, response);
                    break;
                default:
                    sendErrorResponse(response, 400, "Invalid action: " + action);
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    /**
     * Get rider profile
     */
    private void handleGetRiderProfile(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String riderId = request.getParameter("riderId");
        if (riderId == null) {
            sendErrorResponse(response, 400, "Rider ID is required");
            return;
        }

        ServiceResult<Rider> result = riderService.getRiderProfile(riderId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 404, result.getMessage());
        }
    }

    /**
     * Get rider with ride history
     */
    private void handleGetRiderHistory(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String riderId = request.getParameter("riderId");
        if (riderId == null) {
            sendErrorResponse(response, 400, "Rider ID is required");
            return;
        }

        ServiceResult<RiderService.RiderWithHistory> result = riderService.getRiderWithHistory(riderId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 404, result.getMessage());
        }
    }

    /**
     * Get all riders (admin endpoint)
     */
    private void handleGetAllRiders(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        ServiceResult<List<Rider>> result = riderService.getAllRiders();

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 500, result.getMessage());
        }
    }

    /**
     * Get frequent riders
     */
    private void handleGetFrequentRiders(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        ServiceResult<List<Rider>> result = riderService.getFrequentRiders();

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 500, result.getMessage());
        }
    }

    /**
     * Get premium riders
     */
    private void handleGetPremiumRiders(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        ServiceResult<List<Rider>> result = riderService.getPremiumRiders();

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 500, result.getMessage());
        }
    }

    /**
     * Get top spending riders
     */
    private void handleGetTopSpendingRiders(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String limitStr = request.getParameter("limit");
        int limit = 10; // Default limit

        if (limitStr != null) {
            try {
                limit = Integer.parseInt(limitStr);
                if (limit <= 0) {
                    sendErrorResponse(response, 400, "Limit must be positive");
                    return;
                }
            } catch (NumberFormatException e) {
                sendErrorResponse(response, 400, "Invalid limit format");
                return;
            }
        }

        ServiceResult<List<Rider>> result = riderService.getTopSpendingRiders(limit);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 500, result.getMessage());
        }
    }

    /**
     * Check rider eligibility
     */
    private void handleCheckRiderEligibility(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String riderId = request.getParameter("riderId");
        if (riderId == null) {
            sendErrorResponse(response, 400, "Rider ID is required");
            return;
        }

        ServiceResult<Boolean> result = riderService.validateRiderEligibility(riderId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 404, result.getMessage());
        }
    }

    /**
     * Register a new rider
     */
    private void handleRegisterRider(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String riderId = request.getParameter("riderId");
        String name = request.getParameter("name");
        String email = request.getParameter("email");

        if (riderId == null || name == null || email == null) {
            sendErrorResponse(response, 400, "Rider ID, name, and email are required");
            return;
        }

        ServiceResult<Rider> result = riderService.registerRider(riderId, name, email);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 201, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    /**
     * Update rider profile
     */
    private void handleUpdateRiderProfile(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String riderId = request.getParameter("riderId");
        String name = request.getParameter("name");
        String email = request.getParameter("email");

        if (riderId == null) {
            sendErrorResponse(response, 400, "Rider ID is required");
            return;
        }

        ServiceResult<Rider> result = riderService.updateRiderProfile(riderId, name, email);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    /**
     * Process completed ride (update rider statistics)
     */
    private void handleProcessCompletedRide(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String riderId = request.getParameter("riderId");
        String fareAmountStr = request.getParameter("fareAmount");

        if (riderId == null || fareAmountStr == null) {
            sendErrorResponse(response, 400, "Rider ID and fare amount are required");
            return;
        }

        try {
            BigDecimal fareAmount = new BigDecimal(fareAmountStr);
            ServiceResult<Rider> result = riderService.processCompletedRide(riderId, fareAmount);

            if (result.isSuccess()) {
                sendSuccessResponse(response, 200, result.getData(), result.getMessage());
            } else {
                sendErrorResponse(response, 400, result.getMessage());
            }

        } catch (NumberFormatException e) {
            sendErrorResponse(response, 400, "Invalid fare amount format");
        }
    }

    /**
     * Send success response with data
     */
    private void sendSuccessResponse(HttpServletResponse response, int status, Object data, String message)
            throws IOException {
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
     * Convert object to JSON string
     */
    private String objectToJson(Object obj) {
        if (obj instanceof Rider) {
            Rider rider = (Rider) obj;
            return String.format(
                "{\"id\":\"%s\",\"name\":\"%s\",\"email\":\"%s\"," +
                "\"totalRidesCount\":%d,\"totalSpent\":%.2f,\"formattedTotalSpent\":\"%s\"," +
                "\"riderStatus\":\"%s\",\"isActive\":%b,\"isFrequentRider\":%b,\"isPremiumRider\":%b," +
                "\"discountRate\":%.2f}",
                escapeJson(rider.getId()),
                escapeJson(rider.getName()),
                escapeJson(rider.getEmail()),
                rider.getTotalRidesCount(),
                rider.getTotalSpent(),
                escapeJson(rider.getFormattedTotalSpent()),
                escapeJson(rider.getRiderStatus()),
                rider.isActive(),
                rider.isFrequentRider(),
                rider.isPremiumRider(),
                rider.getDiscountRate()
            );
        } else if (obj instanceof RiderService.RiderWithHistory) {
            RiderService.RiderWithHistory rwh = (RiderService.RiderWithHistory) obj;
            StringBuilder sb = new StringBuilder();
            sb.append("{");
            sb.append("\"rider\":").append(objectToJson(rwh.getRider())).append(",");
            sb.append("\"rideHistory\":[");

            List<Ride> rides = rwh.getRideHistory();
            for (int i = 0; i < rides.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(rideToJson(rides.get(i)));
            }

            sb.append("],");
            sb.append("\"totalRidesFromHistory\":").append(rwh.getTotalRides()).append(",");
            sb.append("\"totalSpentFromHistory\":").append(rwh.getTotalSpentFromHistory());
            sb.append("}");
            return sb.toString();
        } else if (obj instanceof BigDecimal) {
            BigDecimal amount = (BigDecimal) obj;
            return String.format("%.2f", amount);
        } else if (obj instanceof Boolean) {
            return obj.toString();
        }
        return "\"" + escapeJson(obj.toString()) + "\"";
    }

    /**
     * Convert Ride to JSON string (simplified for rider context)
     */
    private String rideToJson(Ride ride) {
        return String.format(
            "{\"id\":\"%s\",\"pickupPostcode\":\"%s\",\"destinationPostcode\":\"%s\"," +
            "\"fareEstimate\":%.2f,\"requestedAt\":\"%s\",\"status\":\"%s\"," +
            "\"formattedFare\":\"%s\",\"formattedRequestTime\":\"%s\",\"estimatedDuration\":%d}",
            escapeJson(ride.getId()),
            escapeJson(ride.getPickupPostcode()),
            escapeJson(ride.getDestinationPostcode()),
            ride.getFareEstimate(),
            escapeJson(ride.getRequestedAt().toString()),
            escapeJson(ride.getStatus().name()),
            escapeJson(ride.getFormattedFare()),
            escapeJson(ride.getFormattedRequestTime()),
            ride.getEstimatedDurationMinutes()
        );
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