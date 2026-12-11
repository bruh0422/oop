package model;

/**
 * Standard cinema seat priced at the show's base movie price.
 */
public class RegularSeat extends Seat {
    private static final long serialVersionUID = 1L;

    public RegularSeat(String seatCode) {
        super(seatCode);
    }

    @Override
    public double calculatePrice(double basePrice) {
        return basePrice;
    }

    @Override
    public String getSeatType() {
        return "Regular";
    }
}
