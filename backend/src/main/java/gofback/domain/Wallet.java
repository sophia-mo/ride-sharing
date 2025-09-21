package gofback.domain;

import java.math.BigDecimal;

/**
 * Domain model representing a user's wallet.
 * Handles financial balance and transactions.
 */
public class Wallet {
    private String id;
    private BigDecimal balance;
    private String currency;
    private String userId;

    public Wallet(String id, BigDecimal balance, String currency, String userId) {
        this.id = id;
        this.balance = balance != null ? balance : BigDecimal.ZERO;
        this.currency = currency != null ? currency : "AUD";
        this.userId = userId;

        validateWallet();
    }

    private void validateWallet() {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Wallet ID cannot be null or empty");
        }
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be null or empty");
        }
        if (balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Balance cannot be negative");
        }
        if (currency == null || currency.trim().isEmpty()) {
            throw new IllegalArgumentException("Currency cannot be null or empty");
        }
    }

    // Business logic: Check if wallet has sufficient funds
    public boolean hasSufficientFunds(BigDecimal amount) {
        return balance.compareTo(amount) >= 0;
    }

    // Business logic: Add funds to wallet
    public void addFunds(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        this.balance = this.balance.add(amount);
    }

    // Business logic: Deduct funds from wallet
    public boolean deductFunds(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        if (!hasSufficientFunds(amount)) {
            return false;
        }
        this.balance = this.balance.subtract(amount);
        return true;
    }

    // Getters
    public String getId() {
        return id;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public String getCurrency() {
        return currency;
    }

    public String getUserId() {
        return userId;
    }

    public String getFormattedBalance() {
        return String.format("%s %.2f", currency, balance);
    }

    @Override
    public String toString() {
        return String.format("Wallet{id=%s, userId=%s, balance=%s %s}",
                           id, userId, currency, balance);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Wallet wallet = (Wallet) obj;
        return id.equals(wallet.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}