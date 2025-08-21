package gofback.service;

/**
 * Generic result wrapper for service layer operations.
 * Provides consistent error handling and success/failure indication.
 */
public class ServiceResult<T> {
    private final boolean success;
    private final T data;
    private final String message;
    private final String errorDetails;

    private ServiceResult(boolean success, T data, String message, String errorDetails) {
        this.success = success;
        this.data = data;
        this.message = message;
        this.errorDetails = errorDetails;
    }

    public static <T> ServiceResult<T> success(T data, String message) {
        return new ServiceResult<>(true, data, message, null);
    }

    public static <T> ServiceResult<T> success(T data) {
        return new ServiceResult<>(true, data, "Operation successful", null);
    }

    public static <T> ServiceResult<T> failure(String message) {
        return new ServiceResult<>(false, null, message, null);
    }

    public static <T> ServiceResult<T> failure(String message, String errorDetails) {
        return new ServiceResult<>(false, null, message, errorDetails);
    }

    // Getters
    public boolean isSuccess() {
        return success;
    }

    public boolean isFailure() {
        return !success;
    }

    public T getData() {
        return data;
    }

    public String getMessage() {
        return message;
    }

    public String getErrorDetails() {
        return errorDetails;
    }

    @Override
    public String toString() {
        return String.format("ServiceResult{success=%s, message='%s', data=%s}", 
                           success, message, data);
    }
}