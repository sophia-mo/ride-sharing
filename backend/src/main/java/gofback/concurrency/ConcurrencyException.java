package gofback.concurrency;

/**
 * Exception thrown when a concurrency conflict occurs during lock acquisition.
 * Indicates that an entity is already locked by another thread/process.
 */
public class ConcurrencyException extends RuntimeException {

    /**
     * Constructs a new ConcurrencyException with the specified detail message.
     *
     * @param message The detail message explaining the concurrency conflict
     */
    public ConcurrencyException(String message) {
        super(message);
    }

    /**
     * Constructs a new ConcurrencyException with the specified detail message and cause.
     *
     * @param message The detail message explaining the concurrency conflict
     * @param cause The underlying cause of the exception
     */
    public ConcurrencyException(String message, Throwable cause) {
        super(message, cause);
    }
}
