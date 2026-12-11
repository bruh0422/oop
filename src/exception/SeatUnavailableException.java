package exception;

/**
 * Thrown when one or more requested seats are already booked or unavailable.
 */
public class SeatUnavailableException extends Exception {
    private static final long serialVersionUID = 1L;

    public SeatUnavailableException(String message) {
        super(message);
    }
}
