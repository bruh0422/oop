package model;

import exception.BookingException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import payment.CashPayment;
import payment.PaymentMethod;

/**
 * Represents a ticket booking made by a {@link Customer} for a {@link Show}.
 */
public class Booking implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final double REFUND_RATE = 0.80;

    private final String bookingId;
    private final Customer customer;
    private final Show show;
    private final ArrayList<Seat> seats;
    private final double totalPrice;
    private final PaymentMethod paymentMethod;
    private final String paymentReceipt;
    private boolean cancelled;
    private double refundAmount;
    private String cancelReason;
    private String refundReceipt;

    public Booking(String bookingId, Customer customer, Show show, List<Seat> seats, double totalPrice) {
        this(bookingId, customer, show, seats, totalPrice, new CashPayment(),
                String.format("Paid $%.2f in Cash.", totalPrice));
    }

    public Booking(String bookingId, Customer customer, Show show, List<Seat> seats,
                   double totalPrice, PaymentMethod paymentMethod, String paymentReceipt) {
        if (bookingId == null || bookingId.isBlank()) {
            throw new IllegalArgumentException("Booking ID must not be null or blank.");
        }
        if (customer == null) {
            throw new IllegalArgumentException("Customer must not be null.");
        }
        if (show == null) {
            throw new IllegalArgumentException("Show must not be null.");
        }
        if (seats == null || seats.isEmpty()) {
            throw new IllegalArgumentException("Booking must contain at least one seat.");
        }
        for (Seat seat : seats) {
            if (seat == null) {
                throw new IllegalArgumentException("Booked seats list must not contain null entries.");
            }
        }
        if (totalPrice < 0) {
            throw new IllegalArgumentException("Total price must not be negative.");
        }
        if (paymentMethod == null) {
            throw new IllegalArgumentException("Payment method must not be null.");
        }
        this.bookingId = bookingId.trim();
        this.customer = customer;
        this.show = show;
        this.seats = new ArrayList<>(seats);
        this.totalPrice = totalPrice;
        this.paymentMethod = paymentMethod;
        this.paymentReceipt = (paymentReceipt != null && !paymentReceipt.isBlank())
                ? paymentReceipt.trim()
                : String.format("Paid $%.2f via %s.", totalPrice, paymentMethod.getMethodName());
        this.cancelled = false;
        this.refundAmount = 0.0;
        this.cancelReason = null;
        this.refundReceipt = null;
    }

    public String getBookingId() {
        return bookingId;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Show getShow() {
        return show;
    }

    public List<Seat> getSeats() {
        return Collections.unmodifiableList(seats);
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public String getPaymentReceipt() {
        return paymentReceipt;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public double getRefundAmount() {
        return refundAmount;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public String getRefundReceipt() {
        return refundReceipt;
    }

    public String getSeatCodesSummary() {
        return seats.stream()
                .map(Seat::getSeatCode)
                .collect(Collectors.joining(", "));
    }

    /**
     * Cancels this booking, releases all reserved seats, and calculates the 80% refund.
     *
     * @param reason optional cancellation reason
     * @return the refund amount
     * @throws BookingException if the booking has already been cancelled
     */
    public double cancel(String reason) throws BookingException {
        if (cancelled) {
            throw new BookingException("Booking " + bookingId + " is already cancelled.");
        }
        for (Seat seat : seats) {
            seat.release();
        }
        this.cancelled = true;
        this.refundAmount = totalPrice * REFUND_RATE;
        this.cancelReason = (reason != null && !reason.isBlank()) ? reason.trim() : "No reason provided";
        this.refundReceipt = paymentMethod.refund(this.refundAmount);
        return this.refundAmount;
    }
}
