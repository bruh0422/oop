package exception;

/**
 * Thrown when a booking, cancellation, or show management operation fails validation or business rules.
 */
public class BookingException extends Exception {
    private static final long serialVersionUID = 1L;

    public BookingException(String message) {
        super(message);
    }
}
