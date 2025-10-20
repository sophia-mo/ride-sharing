package gofback.service;

import gofback.datasource.PaymentDataMapper;
import gofback.domain.Payment;

/**
 * Service layer for Payment business logic coordination.
 * Coordinates payment record creation and retrieval operations.
 */
public class PaymentService {

    private final PaymentDataMapper paymentDataMapper;

    public PaymentService() {
        this.paymentDataMapper = new PaymentDataMapper();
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
}