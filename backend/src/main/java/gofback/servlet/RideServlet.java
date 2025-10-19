package gofback.servlet;

import gofback.domain.Ride;
import gofback.domain.RideStatus;
import gofback.domain.Payment;
import gofback.service.RideService;
import gofback.service.PaymentService;
import gofback.service.ServiceResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Servlet for handling Ride operations.
 * Provides REST-like API endpoints for ride management.
 */
@WebServlet("/api/rides")
public class RideServlet extends HttpServlet {

    private RideService rideService;

    @Override
    public void init() throws ServletException {
        super.init();
        this.rideService = new RideService();
    }

    /**
     * Handle OPTIONS requests for CORS preflight
     */
    @Override
    protected void doOptions(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // CORS headers are handled by CorsFilter
        // Return 200 OK for preflight
        response.setStatus(HttpServletResponse.SC_OK);
    }

    /**
     * Handle GET requests
     * - /api/rides?action=available&driverId=xxx : Get available rides for driver
     * - /api/rides?action=history&riderId=xxx : Get ride history for rider
     * - /api/rides?action=driver-history&driverId=xxx : Get ride history for driver
     * - /api/rides?action=fare-estimate&pickup=xxx&destination=xxx : Get fare estimate
     * - /api/rides?action=get&rideId=xxx : Get specific ride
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
                case "available":
                    handleGetAvailableRides(request, response);
                    break;
                case "history":
                    handleGetRideHistory(request, response);
                    break;
                case "driver-history":
                    handleGetDriverRideHistory(request, response);
                    break;
                case "fare-estimate":
                    handleGetFareEstimate(request, response);
                    break;
                case "get":
                    handleGetRide(request, response);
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
     * - /api/rides?action=request : Request a new ride (immediate or scheduled)
     *   Parameters: riderId, pickup, destination, scheduledTime (optional, ISO format: yyyy-MM-ddTHH:mm)
     * - /api/rides?action=accept : Accept a ride
     * - /api/rides?action=update-status : Update ride status
     * - /api/rides?action=cancel : Cancel a ride
     * - /api/rides?action=complete : Complete a ride (Driver)
     *   Parameters: rideId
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
                case "request":
                    handleRequestRide(request, response);
                    break;
                case "accept":
                    handleAcceptRide(request, response);
                    break;
                case "update-status":
                    handleUpdateRideStatus(request, response);
                    break;
                case "cancel":
                    handleCancelRide(request, response);
                    break;
                case "complete":
                    handleCompleteRide(request, response);
                    break;
                default:
                    sendErrorResponse(response, 400, "Invalid action: " + action);
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    /**
     * Get available rides for a driver
     */
    private void handleGetAvailableRides(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String driverId = request.getParameter("driverId");
        if (driverId == null) {
            sendErrorResponse(response, 400, "Driver ID is required");
            return;
        }

        ServiceResult<List<Ride>> result = rideService.getAvailableRidesForDriver(driverId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    /**
     * Get ride history for a rider
     */
    private void handleGetRideHistory(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String riderId = request.getParameter("riderId");
        if (riderId == null) {
            sendErrorResponse(response, 400, "Rider ID is required");
            return;
        }

        ServiceResult<List<Ride>> result = rideService.getRideHistoryForRider(riderId);

        if (result.isSuccess()) {
            sendSuccessResponseWithPayments(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    /**
     * Get ride history for a driver
     */
    private void handleGetDriverRideHistory(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String driverId = request.getParameter("driverId");
        if (driverId == null) {
            sendErrorResponse(response, 400, "Driver ID is required");
            return;
        }

        ServiceResult<List<Ride>> result = rideService.getRideHistoryForDriver(driverId);

        if (result.isSuccess()) {
            sendSuccessResponseWithPayments(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    /**
     * Get fare estimate for a trip
     */
    private void handleGetFareEstimate(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String pickup = request.getParameter("pickup");
        String destination = request.getParameter("destination");

        if (pickup == null || destination == null) {
            sendErrorResponse(response, 400, "Pickup and destination postcodes are required");
            return;
        }

        ServiceResult<BigDecimal> result = rideService.getFareEstimate(pickup, destination);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    /**
     * Get specific ride by ID
     */
    private void handleGetRide(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String rideId = request.getParameter("rideId");
        if (rideId == null) {
            sendErrorResponse(response, 400, "Ride ID is required");
            return;
        }

        ServiceResult<Ride> result = rideService.getRideById(rideId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 404, result.getMessage());
        }
    }

    /**
     * Request a new ride (immediate or scheduled)
     */
    private void handleRequestRide(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String riderId = request.getParameter("riderId");
        String pickup = request.getParameter("pickup");
        String destination = request.getParameter("destination");
        String scheduledTimeStr = request.getParameter("scheduledTime");

        if (riderId == null || pickup == null || destination == null) {
            sendErrorResponse(response, 400, "Rider ID, pickup, and destination are required");
            return;
        }

        ServiceResult<Ride> result;

        try {
            // Check if this is a scheduled ride
            if (scheduledTimeStr != null && !scheduledTimeStr.trim().isEmpty()) {
                // Parse scheduled time (expected format: yyyy-MM-ddTHH:mm)
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
                LocalDateTime scheduledTime = LocalDateTime.parse(scheduledTimeStr, formatter);

                // Request scheduled ride
                result = rideService.requestRide(riderId, pickup, destination, scheduledTime);
            } else {
                // Request immediate ride
                result = rideService.requestRide(riderId, pickup, destination);
            }

            if (result.isSuccess()) {
                sendSuccessResponse(response, 201, result.getData(), result.getMessage());
            } else {
                sendErrorResponse(response, 400, result.getMessage());
            }

        } catch (DateTimeParseException e) {
            sendErrorResponse(response, 400, "Invalid scheduled time format. Use yyyy-MM-ddTHH:mm (e.g., 2025-09-20T14:30)");
        }
    }

    /**
     * Accept a ride
     */
    private void handleAcceptRide(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String rideId = request.getParameter("rideId");
        String driverId = request.getParameter("driverId");

        if (rideId == null || driverId == null) {
            sendErrorResponse(response, 400, "Ride ID and Driver ID are required");
            return;
        }

        ServiceResult<Ride> result = rideService.acceptRide(rideId, driverId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    /**
     * Update ride status
     */
    private void handleUpdateRideStatus(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String rideId = request.getParameter("rideId");
        String status = request.getParameter("status");

        if (rideId == null || status == null) {
            sendErrorResponse(response, 400, "Ride ID and status are required");
            return;
        }

        ServiceResult<Ride> result = rideService.updateRideStatus(rideId, status);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    /**
     * Cancel a ride
     */
    private void handleCancelRide(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String rideId = request.getParameter("rideId");
        if (rideId == null) {
            sendErrorResponse(response, 400, "Ride ID is required");
            return;
        }

        ServiceResult<Ride> result = rideService.cancelRide(rideId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
        }
    }

    /**
     * Complete a ride (Driver completes the ride)
     * This will:
     * - Set ride status to COMPLETED
     * - Deduct fare from rider's wallet
     * - Credit fare to driver's wallet
     * - Create payment record with timestamp
     */
    private void handleCompleteRide(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String rideId = request.getParameter("rideId");
        if (rideId == null) {
            sendErrorResponse(response, 400, "Ride ID is required");
            return;
        }

        ServiceResult<Payment> result = rideService.completeRide(rideId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 400, result.getMessage());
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
     * Send success response with data including payment timestamps for completed rides
     */
    private void sendSuccessResponseWithPayments(HttpServletResponse response, int status, Object data, String message)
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
                    out.print(rideToJsonWithPayment(list.get(i)));
                }
                out.print("]");
            } else {
                out.print(rideToJsonWithPayment(data));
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
        if (obj instanceof Ride) {
            Ride ride = (Ride) obj;
            // Get rider and driver names
            String riderName = ride.getRider() != null ? ride.getRider().getName() : "";
            String driverName = ride.getDriver() != null ? ride.getDriver().getName() : "";

            return String.format(
                "{\"id\":\"%s\",\"pickupPostcode\":\"%s\",\"destinationPostcode\":\"%s\"," +
                "\"fareEstimate\":%.2f,\"requestedAt\":\"%s\",\"status\":\"%s\"," +
                "\"riderId\":\"%s\",\"riderName\":\"%s\",\"driverId\":\"%s\",\"driverName\":\"%s\"," +
                "\"formattedFare\":\"%s\",\"formattedRequestTime\":\"%s\"}",
                escapeJson(ride.getId()),
                escapeJson(ride.getPickupPostcode()),
                escapeJson(ride.getDestinationPostcode()),
                ride.getFareEstimate(),
                escapeJson(ride.getRequestedAt().toString()),
                escapeJson(ride.getStatus().name()),
                escapeJson(ride.getRiderId()),
                escapeJson(riderName),
                escapeJson(ride.getDriverId()),
                escapeJson(driverName),
                escapeJson(ride.getFormattedFare()),
                escapeJson(ride.getFormattedRequestTime())
            );
        } else if (obj instanceof Payment) {
            Payment payment = (Payment) obj;
            return String.format(
                "{\"id\":\"%s\",\"amount\":%.2f,\"currency\":\"%s\"," +
                "\"paidAt\":\"%s\",\"rideId\":\"%s\",\"formattedAmount\":\"%s\"," +
                "\"formattedPaidAt\":\"%s\"}",
                escapeJson(payment.getId()),
                payment.getAmount(),
                escapeJson(payment.getCurrency()),
                escapeJson(payment.getPaidAt().toString()),
                escapeJson(payment.getRideId()),
                escapeJson(payment.getFormattedAmount()),
                escapeJson(payment.getFormattedPaidAt())
            );
        } else if (obj instanceof BigDecimal) {
            BigDecimal amount = (BigDecimal) obj;
            return String.format("%.2f", amount);
        }
        return "\"" + escapeJson(obj.toString()) + "\"";
    }

    /**
     * Convert Ride to JSON with payment timestamp (for ride history)
     */
    private String rideToJsonWithPayment(Object obj) {
        if (!(obj instanceof Ride)) {
            return objectToJson(obj);
        }

        Ride ride = (Ride) obj;
        // Get rider and driver names
        String riderName = ride.getRider() != null ? ride.getRider().getName() : "";
        String driverName = ride.getDriver() != null ? ride.getDriver().getName() : "";

        // Get payment timestamp if ride is completed
        String paymentTimestamp = "";
        String formattedPaymentTime = "";
        if (ride.getStatus() == RideStatus.COMPLETED) {
            try {
                PaymentService paymentService = new PaymentService();
                ServiceResult<Payment> paymentResult = paymentService.getPaymentByRideId(ride.getId());
                if (paymentResult.isSuccess()) {
                    Payment payment = paymentResult.getData();
                    paymentTimestamp = payment.getPaidAt().toString();
                    formattedPaymentTime = payment.getFormattedPaidAt();
                }
            } catch (Exception e) {
                // If payment not found, leave empty
                System.err.println("Warning: Could not fetch payment for ride " + ride.getId() + ": " + e.getMessage());
            }
        }

        return String.format(
            "{\"id\":\"%s\",\"pickupPostcode\":\"%s\",\"destinationPostcode\":\"%s\"," +
            "\"fareEstimate\":%.2f,\"requestedAt\":\"%s\",\"status\":\"%s\"," +
            "\"riderId\":\"%s\",\"riderName\":\"%s\",\"driverId\":\"%s\",\"driverName\":\"%s\"," +
            "\"formattedFare\":\"%s\",\"formattedRequestTime\":\"%s\"," +
            "\"paymentTimestamp\":\"%s\",\"formattedPaymentTime\":\"%s\"}",
            escapeJson(ride.getId()),
            escapeJson(ride.getPickupPostcode()),
            escapeJson(ride.getDestinationPostcode()),
            ride.getFareEstimate(),
            escapeJson(ride.getRequestedAt().toString()),
            escapeJson(ride.getStatus().name()),
            escapeJson(ride.getRiderId()),
            escapeJson(riderName),
            escapeJson(ride.getDriverId()),
            escapeJson(driverName),
            escapeJson(ride.getFormattedFare()),
            escapeJson(ride.getFormattedRequestTime()),
            escapeJson(paymentTimestamp),
            escapeJson(formattedPaymentTime)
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