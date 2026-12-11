package payment;

import exception.BookingException;

/**
 * Mobile wallet payment implementation (e.g., LINE Pay, Apple Pay).
 */
public class MobilePayment implements PaymentMethod {
    private static final long serialVersionUID = 1L;

    private final String provider;
    private final String accountId;

    public MobilePayment(String provider, String accountId) {
        if (provider == null || provider.isBlank()) {
            throw new IllegalArgumentException("Payment provider must not be null or blank.");
        }
        if (accountId == null || accountId.isBlank()) {
            throw new IllegalArgumentException("Mobile payment account ID must not be null or blank.");
        }
        this.provider = provider.trim();
        this.accountId = accountId.trim();
    }

    @Override
    public String getMethodName() {
        return provider + " (" + accountId + ")";
    }

    @Override
    public String pay(double amount) throws BookingException {
        if (amount < 0) {
            throw new BookingException("Payment amount must not be negative.");
        }
        return String.format("Paid $%.2f via %s (%s).", amount, provider, accountId);
    }

    @Override
    public String refund(double amount) {
        return String.format("Refunded $%.2f to %s (%s).", amount, provider, accountId);
    }
}
