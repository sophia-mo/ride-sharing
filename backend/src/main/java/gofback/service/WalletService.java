package gofback.service;

import gofback.concurrency.ConcurrencyException;
import gofback.concurrency.LockConfiguration;
import gofback.concurrency.LockManager;
import gofback.datasource.WalletDataMapper;
import gofback.datasource.UserDataMapper;
import gofback.domain.Wallet;

import java.math.BigDecimal;

/**
 * Service layer for Wallet business logic coordination.
 * Coordinates between Wallet domain models and data access objects.
 *
 * This service handles wallet-specific operations and business rules,
 * including role-based access control for wallet updates.
 */
public class WalletService {

    private final WalletDataMapper walletDataMapper;
    private final UserDataMapper userDataMapper;

    public WalletService() {
        this.walletDataMapper = new WalletDataMapper();
        this.userDataMapper = new UserDataMapper();
    }

    // Constructor for testing with dependency injection
    public WalletService(WalletDataMapper walletDataMapper, UserDataMapper userDataMapper) {
        this.walletDataMapper = walletDataMapper;
        this.userDataMapper = userDataMapper;
    }

    /**
     * Get wallet information by user ID
     */
    public ServiceResult<Wallet> getWalletByUserId(String userId) {
        try {
            if (userId == null || userId.trim().isEmpty()) {
                return ServiceResult.failure("User ID cannot be empty");
            }

            Wallet wallet = walletDataMapper.findByUserId(userId);
            if (wallet == null) {
                return ServiceResult.failure("Wallet not found for user");
            }

            return ServiceResult.success(wallet, "Wallet retrieved successfully");

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving wallet: " + e.getMessage());
        }
    }

    /**
     * Create a new wallet for a user
     */
    public ServiceResult<Wallet> createWalletForUser(String userId, BigDecimal initialBalance, String currency) {
        try {
            if (userId == null || userId.trim().isEmpty()) {
                return ServiceResult.failure("User ID cannot be empty");
            }

            // Check if wallet already exists
            if (walletDataMapper.userHasWallet(userId)) {
                return ServiceResult.failure("Wallet already exists for this user");
            }

            // Set default values if not provided
            BigDecimal balance = initialBalance != null ? initialBalance : new BigDecimal("100.00");
            String walletCurrency = currency != null ? currency : "AUD";

            // Create wallet through data mapper
            boolean created = walletDataMapper.createWalletForUser(userId, balance, walletCurrency);

            if (created) {
                Wallet wallet = walletDataMapper.findByUserId(userId);
                return ServiceResult.success(wallet, "Wallet created successfully");
            } else {
                return ServiceResult.failure("Failed to create wallet");
            }

        } catch (Exception e) {
            return ServiceResult.failure("Error creating wallet: " + e.getMessage());
        }
    }

    /**
     * Add funds to wallet (Rider only)
     * Enforces business rule: Only riders can add funds to their wallet
     * Uses pessimistic locking to prevent concurrent modifications
     */
    public ServiceResult<Wallet> addFunds(String userId, BigDecimal amount) {
        if (userId == null || userId.trim().isEmpty()) {
            return ServiceResult.failure("User ID cannot be empty");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return ServiceResult.failure("Amount must be positive");
        }

        String lockOwner = Thread.currentThread().getName();
        LockManager lockManager = LockManager.getInstance();

        try {
            // Acquire lock on user's wallet
            lockManager.acquireLockWithTimeout(
                "wallet:" + userId,
                lockOwner,
                LockConfiguration.LOCK_TIMEOUT_MS,
                LockConfiguration.MAX_RETRY_ATTEMPTS
            );

            try {
                // Check user role - only riders can add funds
                String userRole = userDataMapper.getUserRole(userId);
                if (userRole == null) {
                    return ServiceResult.failure("User not found");
                }
                if (!"rider".equalsIgnoreCase(userRole)) {
                    return ServiceResult.failure("Only riders can add funds to their wallet");
                }

                // Get existing wallet
                Wallet wallet = walletDataMapper.findByUserId(userId);
                if (wallet == null) {
                    return ServiceResult.failure("Wallet not found for user");
                }

                // Add funds using domain model business logic
                wallet.addFunds(amount);

                // Update in database
                boolean updated = walletDataMapper.updateBalance(userId, wallet.getBalance());
                if (updated) {
                    return ServiceResult.success(wallet,
                        String.format("Successfully added %s to wallet", wallet.getCurrency() + " " + amount));
                } else {
                    return ServiceResult.failure("Failed to update wallet balance");
                }

            } finally {
                lockManager.releaseLock("wallet:" + userId, lockOwner);
            }

        } catch (ConcurrencyException e) {
            return ServiceResult.failure("Wallet is currently being processed. Please try again.");
        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Error adding funds: " + e.getMessage());
        }
    }

    /**
     * Deduct funds from wallet (used for ride payments)
     * Can be used for both riders and drivers
     * Uses pessimistic locking to prevent concurrent modifications
     */
    public ServiceResult<Wallet> deductFunds(String userId, BigDecimal amount) {
        if (userId == null || userId.trim().isEmpty()) {
            return ServiceResult.failure("User ID cannot be empty");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return ServiceResult.failure("Amount must be positive");
        }

        String lockOwner = Thread.currentThread().getName();
        LockManager lockManager = LockManager.getInstance();

        try {
            // Acquire lock on user's wallet
            lockManager.acquireLockWithTimeout(
                "wallet:" + userId,
                lockOwner,
                LockConfiguration.LOCK_TIMEOUT_MS,
                LockConfiguration.MAX_RETRY_ATTEMPTS
            );

            try {
                // Get existing wallet
                Wallet wallet = walletDataMapper.findByUserId(userId);
                if (wallet == null) {
                    return ServiceResult.failure("Wallet not found for user");
                }

                // Check if sufficient funds available
                if (!wallet.hasSufficientFunds(amount)) {
                    return ServiceResult.failure("Insufficient funds in wallet");
                }

                // Deduct funds using domain model business logic
                boolean deducted = wallet.deductFunds(amount);
                if (!deducted) {
                    return ServiceResult.failure("Failed to deduct funds (insufficient balance)");
                }

                // Update in database
                boolean updated = walletDataMapper.updateBalance(userId, wallet.getBalance());
                if (updated) {
                    return ServiceResult.success(wallet,
                        String.format("Successfully deducted %s from wallet", wallet.getCurrency() + " " + amount));
                } else {
                    return ServiceResult.failure("Failed to update wallet balance");
                }

            } finally {
                lockManager.releaseLock("wallet:" + userId, lockOwner);
            }

        } catch (ConcurrencyException e) {
            return ServiceResult.failure("Wallet is currently being processed. Please try again.");
        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Error deducting funds: " + e.getMessage());
        }
    }

    /**
     * Check if user has sufficient funds for a transaction
     */
    public ServiceResult<Boolean> hasSufficientFunds(String userId, BigDecimal amount) {
        try {
            if (userId == null || userId.trim().isEmpty()) {
                return ServiceResult.failure("User ID cannot be empty");
            }
            if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
                return ServiceResult.failure("Amount cannot be negative");
            }

            Wallet wallet = walletDataMapper.findByUserId(userId);
            if (wallet == null) {
                return ServiceResult.failure("Wallet not found for user");
            }

            boolean sufficient = wallet.hasSufficientFunds(amount);
            String message = sufficient ?
                "Sufficient funds available" :
                "Insufficient funds";

            return ServiceResult.success(sufficient, message);

        } catch (Exception e) {
            return ServiceResult.failure("Error checking funds: " + e.getMessage());
        }
    }

    /**
     * Get wallet balance (available to both riders and drivers)
     */
    public ServiceResult<BigDecimal> getBalance(String userId) {
        try {
            if (userId == null || userId.trim().isEmpty()) {
                return ServiceResult.failure("User ID cannot be empty");
            }

            Wallet wallet = walletDataMapper.findByUserId(userId);
            if (wallet == null) {
                return ServiceResult.failure("Wallet not found for user");
            }

            return ServiceResult.success(wallet.getBalance(), "Balance retrieved successfully");

        } catch (Exception e) {
            return ServiceResult.failure("Error retrieving balance: " + e.getMessage());
        }
    }

    /**
     * Check if user can add funds (role-based business rule)
     */
    public ServiceResult<Boolean> canAddFunds(String userId) {
        try {
            if (userId == null || userId.trim().isEmpty()) {
                return ServiceResult.failure("User ID cannot be empty");
            }

            String userRole = userDataMapper.getUserRole(userId);
            if (userRole == null) {
                return ServiceResult.failure("User not found");
            }

            boolean canAdd = "rider".equalsIgnoreCase(userRole);
            String message = canAdd ?
                "User can add funds to wallet" :
                "Only riders can add funds to their wallet";

            return ServiceResult.success(canAdd, message);

        } catch (Exception e) {
            return ServiceResult.failure("Error checking permissions: " + e.getMessage());
        }
    }

    /**
     * Credit funds to wallet (for internal system use, e.g., payment processing)
     * This method bypasses role restrictions and can be used to credit both riders and drivers
     */
    public ServiceResult<Wallet> creditFunds(String userId, BigDecimal amount) {
        try {
            if (userId == null || userId.trim().isEmpty()) {
                return ServiceResult.failure("User ID cannot be empty");
            }
            if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                return ServiceResult.failure("Amount must be positive");
            }

            // Get existing wallet
            Wallet wallet = walletDataMapper.findByUserId(userId);
            if (wallet == null) {
                return ServiceResult.failure("Wallet not found for user");
            }

            // Add funds using domain model business logic
            wallet.addFunds(amount);

            // Update in database
            boolean updated = walletDataMapper.updateBalance(userId, wallet.getBalance());
            if (updated) {
                return ServiceResult.success(wallet,
                    String.format("Successfully credited %s to wallet", wallet.getCurrency() + " " + amount));
            } else {
                return ServiceResult.failure("Failed to update wallet balance");
            }

        } catch (IllegalArgumentException e) {
            return ServiceResult.failure("Invalid input: " + e.getMessage());
        } catch (Exception e) {
            return ServiceResult.failure("Error crediting funds: " + e.getMessage());
        }
    }
}