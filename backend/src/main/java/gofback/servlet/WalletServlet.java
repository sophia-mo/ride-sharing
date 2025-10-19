package gofback.servlet;

import gofback.domain.Wallet;
import gofback.service.WalletService;
import gofback.service.ServiceResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;

/**
 * Servlet for handling Wallet operations.
 * Provides REST-like API endpoints for wallet management.
 * Enforces role-based access control: only riders can add funds.
 */
@WebServlet("/api/wallet")
public class WalletServlet extends HttpServlet {

    private WalletService walletService;

    @Override
    public void init() throws ServletException {
        super.init();
        this.walletService = new WalletService();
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
     * - /api/wallet?action=view&userId=xxx : Get wallet information
     * - /api/wallet?action=balance&userId=xxx : Get wallet balance only
     * - /api/wallet?action=check-funds&userId=xxx&amount=50.00 : Check if sufficient funds
     * - /api/wallet?action=can-add-funds&userId=xxx : Check if user can add funds (role-based)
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
                case "view":
                    handleViewWallet(request, response);
                    break;
                case "balance":
                    handleGetBalance(request, response);
                    break;
                case "check-funds":
                    handleCheckFunds(request, response);
                    break;
                case "can-add-funds":
                    handleCanAddFunds(request, response);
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
     * - /api/wallet?action=create : Create wallet for user
     *   Parameters: userId, initialBalance (optional), currency (optional)
     * - /api/wallet?action=add-funds : Add funds to wallet (Rider only)
     *   Parameters: userId, amount
     * - /api/wallet?action=deduct-funds : Deduct funds from wallet
     *   Parameters: userId, amount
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
                case "create":
                    handleCreateWallet(request, response);
                    break;
                case "add-funds":
                    handleAddFunds(request, response);
                    break;
                case "deduct-funds":
                    handleDeductFunds(request, response);
                    break;
                default:
                    sendErrorResponse(response, 400, "Invalid action: " + action);
            }
        } catch (Exception e) {
            sendErrorResponse(response, 500, "Internal server error: " + e.getMessage());
        }
    }

    /**
     * View wallet information
     */
    private void handleViewWallet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String userId = request.getParameter("userId");
        if (userId == null) {
            sendErrorResponse(response, 400, "User ID is required");
            return;
        }

        ServiceResult<Wallet> result = walletService.getWalletByUserId(userId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 404, result.getMessage());
        }
    }

    /**
     * Get wallet balance
     */
    private void handleGetBalance(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String userId = request.getParameter("userId");
        if (userId == null) {
            sendErrorResponse(response, 400, "User ID is required");
            return;
        }

        ServiceResult<BigDecimal> result = walletService.getBalance(userId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 404, result.getMessage());
        }
    }

    /**
     * Check if user has sufficient funds
     */
    private void handleCheckFunds(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String userId = request.getParameter("userId");
        String amountStr = request.getParameter("amount");

        if (userId == null || amountStr == null) {
            sendErrorResponse(response, 400, "User ID and amount are required");
            return;
        }

        try {
            BigDecimal amount = new BigDecimal(amountStr);
            ServiceResult<Boolean> result = walletService.hasSufficientFunds(userId, amount);

            if (result.isSuccess()) {
                sendSuccessResponse(response, 200, result.getData(), result.getMessage());
            } else {
                sendErrorResponse(response, 400, result.getMessage());
            }

        } catch (NumberFormatException e) {
            sendErrorResponse(response, 400, "Invalid amount format");
        }
    }

    /**
     * Check if user can add funds (role-based)
     */
    private void handleCanAddFunds(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String userId = request.getParameter("userId");
        if (userId == null) {
            sendErrorResponse(response, 400, "User ID is required");
            return;
        }

        ServiceResult<Boolean> result = walletService.canAddFunds(userId);

        if (result.isSuccess()) {
            sendSuccessResponse(response, 200, result.getData(), result.getMessage());
        } else {
            sendErrorResponse(response, 404, result.getMessage());
        }
    }

    /**
     * Create wallet for user
     */
    private void handleCreateWallet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String userId = request.getParameter("userId");
        String initialBalanceStr = request.getParameter("initialBalance");
        String currency = request.getParameter("currency");

        if (userId == null) {
            sendErrorResponse(response, 400, "User ID is required");
            return;
        }

        try {
            BigDecimal initialBalance = null;
            if (initialBalanceStr != null && !initialBalanceStr.trim().isEmpty()) {
                initialBalance = new BigDecimal(initialBalanceStr);
            }

            ServiceResult<Wallet> result = walletService.createWalletForUser(userId, initialBalance, currency);

            if (result.isSuccess()) {
                sendSuccessResponse(response, 201, result.getData(), result.getMessage());
            } else {
                sendErrorResponse(response, 400, result.getMessage());
            }

        } catch (NumberFormatException e) {
            sendErrorResponse(response, 400, "Invalid initial balance format");
        }
    }

    /**
     * Add funds to wallet (Rider only)
     */
    private void handleAddFunds(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String userId = request.getParameter("userId");
        String amountStr = request.getParameter("amount");

        if (userId == null || amountStr == null) {
            sendErrorResponse(response, 400, "User ID and amount are required");
            return;
        }

        try {
            BigDecimal amount = new BigDecimal(amountStr);
            ServiceResult<Wallet> result = walletService.addFunds(userId, amount);

            if (result.isSuccess()) {
                sendSuccessResponse(response, 200, result.getData(), result.getMessage());
            } else {
                // Check if it's a permission error (driver trying to add funds)
                if (result.getMessage().contains("Only riders")) {
                    sendErrorResponse(response, 403, result.getMessage());
                } else {
                    sendErrorResponse(response, 400, result.getMessage());
                }
            }

        } catch (NumberFormatException e) {
            sendErrorResponse(response, 400, "Invalid amount format");
        }
    }

    /**
     * Deduct funds from wallet
     */
    private void handleDeductFunds(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String userId = request.getParameter("userId");
        String amountStr = request.getParameter("amount");

        if (userId == null || amountStr == null) {
            sendErrorResponse(response, 400, "User ID and amount are required");
            return;
        }

        try {
            BigDecimal amount = new BigDecimal(amountStr);
            ServiceResult<Wallet> result = walletService.deductFunds(userId, amount);

            if (result.isSuccess()) {
                sendSuccessResponse(response, 200, result.getData(), result.getMessage());
            } else {
                sendErrorResponse(response, 400, result.getMessage());
            }

        } catch (NumberFormatException e) {
            sendErrorResponse(response, 400, "Invalid amount format");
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
            out.print(objectToJson(data));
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
        if (obj instanceof Wallet) {
            Wallet wallet = (Wallet) obj;
            return String.format(
                "{\"id\":\"%s\",\"balance\":%.2f,\"currency\":\"%s\"," +
                "\"userId\":\"%s\",\"formattedBalance\":\"%s\"}",
                escapeJson(wallet.getId()),
                wallet.getBalance(),
                escapeJson(wallet.getCurrency()),
                escapeJson(wallet.getUserId()),
                escapeJson(wallet.getFormattedBalance())
            );
        } else if (obj instanceof BigDecimal) {
            BigDecimal amount = (BigDecimal) obj;
            return String.format("%.2f", amount);
        } else if (obj instanceof Boolean) {
            return obj.toString();
        }
        return "\"" + escapeJson(obj.toString()) + "\"";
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