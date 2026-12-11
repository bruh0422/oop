package model;

/**
 * Premium VIP seat priced at 1.5x the show's base movie price.
 */
public class VipSeat extends Seat {
    private static final long serialVersionUID = 1L;
    private static final double PREMIUM_MULTIPLIER = 1.5;

    public VipSeat(String seatCode) {
        super(seatCode);
    }

    @Override
    public double calculatePrice(double basePrice) {
        return basePrice * PREMIUM_MULTIPLIER;
    }

    @Override
    public String getSeatType() {
        return "VIP";
    }
}
