package gofback.concurrency;

/**
 * Configuration constants for pessimistic locking behavior.
 * Centralizes timeout and retry settings for lock acquisition.
 */
public class LockConfiguration {

    /**
     * Maximum time to wait for lock acquisition per attempt (milliseconds).
     * Default: 5 seconds
     */
    public static final long LOCK_TIMEOUT_MS = 5000;

    /**
     * Maximum number of retry attempts for lock acquisition.
     * Default: 3 retries
     */
    public static final int MAX_RETRY_ATTEMPTS = 3;

    /**
     * Initial delay before first retry (milliseconds).
     * Subsequent retries use exponential backoff.
     * Default: 100ms
     */
    public static final long INITIAL_RETRY_DELAY_MS = 100;

    /**
     * Maximum delay between retries (milliseconds).
     * Caps exponential backoff to prevent excessive wait times.
     * Default: 2 seconds
     */
    public static final long MAX_RETRY_DELAY_MS = 2000;

    // Private constructor to prevent instantiation
    private LockConfiguration() {
        throw new UnsupportedOperationException("LockConfiguration is a utility class and cannot be instantiated");
    }
}
