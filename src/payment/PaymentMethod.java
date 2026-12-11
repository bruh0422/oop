package payment;

import exception.BookingException;
import java.io.Serializable;

/**
 * Interface defining a payment method for ticket purchases and refunds.
 * Demonstrates interface polymorphism (multiple implementations behind one contract).
 */
public interface PaymentMethod extends Serializable {

    String getMethodName();

    String pay(double amount) throws BookingException;

    String refund(double amount);
}
