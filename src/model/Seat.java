package model;

import exception.SeatUnavailableException;
import java.io.Serializable;

/**
 * Abstract base class representing a seat in a cinema show.
 * Subclasses define specific pricing multipliers and seat type labels.
 */
public abstract class Seat implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String seatCode;
    private boolean booked;

    protected Seat(String seatCode) {
        if (seatCode == null || seatCode.isBlank()) {
            throw new IllegalArgumentException("Seat code must not be null or blank.");
        }
        this.seatCode = seatCode.trim();
        this.booked = false;
    }

    public String getSeatCode() {
        return seatCode;
    }

    public boolean isBooked() {
        return booked;
    }

    /**
     * Marks the seat as booked if it is currently available.
     *
     * @throws SeatUnavailableException if the seat is already booked
     */
    public void book() throws SeatUnavailableException {
        if (booked) {
            throw new SeatUnavailableException("Seat " + seatCode + " is already booked.");
        }
        this.booked = true;
    }

    /**
     * Releases the seat back to available status.
     */
    public void release() {
        this.booked = false;
    }

    public abstract double calculatePrice(double basePrice);

    public abstract String getSeatType();
}
