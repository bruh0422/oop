package payment;

import exception.BookingException;

/**
 * Credit card payment implementation with card number validation and masking.
 */
public class CreditCardPayment implements PaymentMethod {
    private static final long serialVersionUID = 1L;

    private final String maskedCardNumber;

    public CreditCardPayment(String cardNumber) {
        if (cardNumber == null) {
            throw new IllegalArgumentException("Card number must not be null.");
        }
        String digits = cardNumber.replaceAll("[\\s-]+", "");
        if (!digits.matches("\\d{12,19}")) {
            throw new IllegalArgumentException("Card number must contain 12 to 19 digits.");
        }
        this.maskedCardNumber = "****-" + digits.substring(digits.length() - 4);
    }

    @Override
    public String getMethodName() {
        return "Credit Card (" + maskedCardNumber + ")";
    }

    @Override
    public String pay(double amount) throws BookingException {
        if (amount < 0) {
            throw new BookingException("Payment amount must not be negative.");
        }
        return String.format("Charged $%.2f to Credit Card (%s).", amount, maskedCardNumber);
    }

    @Override
    public String refund(double amount) {
        return String.format("Refunded $%.2f to Credit Card (%s).", amount, maskedCardNumber);
    }
}
