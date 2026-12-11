package payment;

import exception.BookingException;

/**
 * Cash payment implementation.
 */
public class CashPayment implements PaymentMethod {
    private static final long serialVersionUID = 1L;

    @Override
    public String getMethodName() {
        return "Cash";
    }

    @Override
    public String pay(double amount) throws BookingException {
        if (amount < 0) {
            throw new BookingException("Payment amount must not be negative.");
        }
        return String.format("Paid $%.2f in Cash.", amount);
    }

    @Override
    public String refund(double amount) {
        return String.format("Refunded $%.2f in Cash at box office.", amount);
    }
}
