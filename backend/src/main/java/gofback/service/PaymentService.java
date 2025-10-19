package gofback.service;

import gofback.datasource.PaymentDataMapper;
import gofback.domain.Payment;

import java.math.BigDecimal;
import java.util.List;

/**
 * Service layer for Payment business logic coordination.
 * Coordinates payment record creation and retrieval operations.
 */
public class PaymentService {

    private final PaymentDataMapper paymentDataMapper;

    public PaymentService() {
        this.paymentDataMapper = new PaymentDataMapper();
    }

    // Constructor for testing with dependency injection
    public PaymentService(PaymentDataMapper paymentDataMapper) {
        this.paymentDataMapper = paymentDataMapper;
    }

    /**
     * Create a payment record for a completed ride
     */
    public ServiceResult<Payment> createPayment(BigDecimal amount, String currency, String rideId) {
        try {
            if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                return ServiceResult.failure("Payment amount must be positive");
            }
            if (currency == null || currency.trim().isEmpty()) {
                return ServiceResult.failure("Currency cannot be empty");
            }
            if (rideId == null || rideId.trim().isEmpty()) {
                return ServiceResult.failure("Ride ID cannot be empty");
            }

            // Check if payment already exists for this ride
            if (paymentDataMapper.paymentExistsForRide(rideId)) {
                return ServiceResult.failure("Payment already exists for this ride");
            }

            // Create payment domain object
            Payment payment = new Payment(amount, currency, rideId);

            // Save to database
            boolean saved = paymentDataMapper.save(payment);
            if (saved) {
                return ServiceResult.success(payment,
                    String.format("Payment of %s %.2f created successfully", currency, amount));
            } else {
                return ServiceResult.failure("Failed to save payment record");
            }

        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid payment data: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Error creating payment: " + e.getMessage());
        }
    }

    /**
     * Get payment record by ride ID
     */
    public ServiceResult<Payment> getPaymentByRideId(String rideId) {
        try {
            if (rideId == null || rideId.trim().isEmpty()) {
                return ServiceResult.failure("Ride ID cannot be empty");
            }

            Payment payment = paymentDataMapper.findByRideId(rideId);
            if (payment == null) {
                return ServiceResult.failure("Payment not found for this ride");
            }

            return ServiceResult.success(payment, "Payment retrieved successfully");

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving payment: " + e.getMessage());
        }
    }

    /**
     * Get payment record by payment ID
     */
    public ServiceResult<Payment> getPaymentById(String paymentId) {
        try {
            if (paymentId == null || paymentId.trim().isEmpty()) {
                return ServiceResult.failure("Payment ID cannot be empty");
            }

            Payment payment = paymentDataMapper.findById(paymentId);
            if (payment == null) {
                return ServiceResult.failure("Payment not found");
            }

            return ServiceResult.success(payment, "Payment retrieved successfully");

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving payment: " + e.getMessage());
        }
    }

    /**
     * Get all payments for a user (as rider or driver)
     */
    public ServiceResult<List<Payment>> getPaymentsByUserId(String userId) {
        try {
            if (userId == null || userId.trim().isEmpty()) {
                return ServiceResult.failure("User ID cannot be empty");
            }

            List<Payment> payments = paymentDataMapper.findPaymentsByUserId(userId);

            return ServiceResult.success(payments,
                String.format("Retrieved %d payment(s)", payments.size()));

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving payments: " + e.getMessage());
        }
    }

    /**
     * Check if payment exists for a ride
     */
    public ServiceResult<Boolean> paymentExistsForRide(String rideId) {
        try {
            if (rideId == null || rideId.trim().isEmpty()) {
                return ServiceResult.failure("Ride ID cannot be empty");
            }

            boolean exists = paymentDataMapper.paymentExistsForRide(rideId);
            String message = exists ?
                "Payment exists for this ride" :
                "No payment found for this ride";

            return ServiceResult.success(exists, message);

        } catch (Exception e) {
            return ServiceResult.failure("Error checking payment existence: " + e.getMessage());
        }
    }
}