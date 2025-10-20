package gofback.concurrency;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Singleton Lock Manager for pessimistic locking of domain objects.
 * Uses exclusive locks to prevent concurrent modifications to the same entity.
 *
 * Thread-safe implementation using ConcurrentHashMap for lock tracking.
 */
public class LockManager {

    private static LockManager instance;

    // Key: lockable entity ID (e.g., ride ID)
    // Value: owner thread name
    private ConcurrentMap<String, String> lockMap;

    /**
     * Get singleton instance with thread-safe lazy initialization
     */
    public static synchronized LockManager getInstance() {
        if (instance == null) {
            instance = new LockManager();
        }
        return instance;
    }

    private LockManager() {
        lockMap = new ConcurrentHashMap<>();
    }

    /**
     * Acquire exclusive lock on an entity.
     * Throws ConcurrencyException if lock is already held by another thread.
     *
     * @param lockable The entity ID to lock
     * @param owner The thread/owner attempting to acquire lock
     * @throws ConcurrencyException if lock cannot be acquired
     */
    public void acquireLock(String lockable, String owner) {
        if (lockable == null || lockable.trim().isEmpty()) {
            throw new IllegalArgumentException("Lockable entity ID cannot be null or empty");
        }
        if (owner == null || owner.trim().isEmpty()) {
            throw new IllegalArgumentException("Owner cannot be null or empty");
        }

        String existingOwner = lockMap.putIfAbsent(lockable, owner);
        if (existingOwner != null) {
            // Lock already held by another thread
            if (!existingOwner.equals(owner)) {
                throw new ConcurrencyException(
                    "Concurrency exception: " + owner + " could not acquire lock for " + lockable +
                    " (currently locked by " + existingOwner + ")"
                );
            }
            // Lock already held by same owner (reentrant scenario) - allow it
        }
    }

    /**
     * Acquire lock with automatic retry on failure.
     * Implements exponential backoff retry strategy.
     *
     * @param lockable The entity ID to lock
     * @param owner The thread/owner attempting to acquire lock
     * @param timeoutMs Maximum time to wait for lock acquisition per attempt
     * @param maxRetries Maximum number of retry attempts
     * @throws ConcurrencyException if lock cannot be acquired after all retries
     */
    public void acquireLockWithTimeout(String lockable, String owner, long timeoutMs, int maxRetries) {
        if (maxRetries < 0) {
            throw new IllegalArgumentException("Max retries cannot be negative");
        }
        if (timeoutMs < 0) {
            throw new IllegalArgumentException("Timeout cannot be negative");
        }

        int attempts = 0;
        long retryDelay = LockConfiguration.INITIAL_RETRY_DELAY_MS;

        while (attempts <= maxRetries) {
            try {
                acquireLock(lockable, owner);
                return; // Lock acquired successfully
            } catch (ConcurrencyException e) {
                attempts++;
                if (attempts > maxRetries) {
                    throw new ConcurrencyException(
                        "Failed to acquire lock for " + lockable + " after " + maxRetries +
                        " retries. " + e.getMessage()
                    );
                }

                // Wait before retrying (exponential backoff)
                try {
                    Thread.sleep(Math.min(retryDelay, timeoutMs));
                    retryDelay *= 2; // Exponential backoff
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new ConcurrencyException(
                        "Lock acquisition interrupted for " + lockable + ": " + ie.getMessage()
                    );
                }
            }
        }
    }

    /**
     * Release lock on an entity.
     *
     * @param lockable The entity ID to unlock
     * @param owner The thread/owner releasing the lock
     */
    public void releaseLock(String lockable, String owner) {
        if (lockable == null || lockable.trim().isEmpty()) {
            return; // Silently ignore null/empty lockable on release
        }

        String currentOwner = lockMap.get(lockable);
        if (currentOwner != null && currentOwner.equals(owner)) {
            lockMap.remove(lockable);
        }
        // Silently ignore if lock not held or held by different owner
    }

    /**
     * Check if a specific thread owns the lock on an entity.
     *
     * @param lockable The entity ID
     * @param owner The thread/owner to check
     * @return true if the specified owner holds the lock
     */
    public boolean hasLock(String lockable, String owner) {
        if (lockable == null || owner == null) {
            return false;
        }
        String currentOwner = lockMap.get(lockable);
        return owner.equals(currentOwner);
    }

    /**
     * Check if an entity is currently locked by any thread.
     *
     * @param lockable The entity ID
     * @return true if locked
     */
    public boolean isLocked(String lockable) {
        if (lockable == null) {
            return false;
        }
        return lockMap.containsKey(lockable);
    }

    /**
     * Get the current owner of a lock.
     *
     * @param lockable The entity ID
     * @return The owner thread name, or null if not locked
     */
    public String getLockOwner(String lockable) {
        if (lockable == null) {
            return null;
        }
        return lockMap.get(lockable);
    }

    /**
     * Clear all locks.
     */
    public void clearLocks() {
        lockMap.clear();
    }

    /**
     * Get count of currently held locks.
     *
     * @return Number of active locks
     */
    public int getLockCount() {
        return lockMap.size();
    }
}
