package service;

import exception.BookingException;
import exception.SeatUnavailableException;
import java.util.List;
import model.Booking;
import model.CinemaHall;
import model.Customer;
import model.Movie;
import model.Show;
import payment.PaymentMethod;

/**
 * Service interface defining all customer-facing and administrative cinema operations.
 */
public interface CinemaHallService {

    List<Show> getAvailableShows();

    List<Show> searchShows(String keyword);

    List<Movie> getMovies();

    List<CinemaHall> getHalls();

    List<Booking> getAllBookings();

    double previewTotalPrice(Customer customer, String showId, List<String> seatCodes)
            throws BookingException, SeatUnavailableException;

    Booking bookTickets(Customer customer, String showId, List<String> seatCodes)
            throws BookingException, SeatUnavailableException;

    Booking bookTickets(Customer customer, String showId, List<String> seatCodes, PaymentMethod paymentMethod)
            throws BookingException, SeatUnavailableException;

    double cancelBooking(String bookingId, String reason) throws BookingException;

    Movie addMovie(String title, String genre, int durationMinutes, double basePrice)
            throws BookingException;

    CinemaHall addHall(String name, int rows, int cols) throws BookingException;

    CinemaHall updateHall(String hallId, String name, int rows, int cols) throws BookingException;

    Show addShow(String movieId, String hallId, String showTime) throws BookingException;

    Show updateShow(String showId, String movieId, String hallId, String showTime) throws BookingException;

    void removeShow(String showId) throws BookingException;

    double getTotalRevenue();
}
