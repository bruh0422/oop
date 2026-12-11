package service;

import exception.BookingException;
import exception.SeatUnavailableException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import model.Booking;
import model.CinemaHall;
import model.Customer;
import model.Movie;
import model.Seat;
import model.Show;
import payment.CashPayment;
import payment.PaymentMethod;

/**
 * Core implementation of {@link CinemaHallService} managing movies, halls, shows, and bookings.
 */
public class CinemaSystem implements CinemaHallService, Serializable {
    private static final long serialVersionUID = 1L;

    public static final String DEFAULT_DATA_FILE = "cinema_data.ser";

    private final ArrayList<Movie> movies;
    private final ArrayList<CinemaHall> halls;
    private final ArrayList<Show> shows;
    private final ArrayList<Booking> bookings;

    private int nextMovieId;
    private int nextHallId;
    private int nextShowId;
    private int nextBookingId;

    public CinemaSystem() {
        this.movies = new ArrayList<>();
        this.halls = new ArrayList<>();
        this.shows = new ArrayList<>();
        this.bookings = new ArrayList<>();
        this.nextMovieId = 1;
        this.nextHallId = 1;
        this.nextShowId = 1;
        this.nextBookingId = 1;
    }

    /**
     * Populates the system with initial sample movies, cinema halls, and scheduled shows.
     */
    public void seedSampleData() {
        Movie m1 = createMovie("Interstellar", "Sci-Fi", 169, 15.00);
        Movie m2 = createMovie("Spirited Away", "Animation", 125, 12.00);
        Movie m3 = createMovie("Inception", "Action", 148, 14.00);

        CinemaHall h1 = createHall("Hall 1 (IMAX)", 4, 6);
        CinemaHall h2 = createHall("Hall 2 (Standard)", 4, 5);

        createShow(m1, h1, "2026-12-10 18:30");
        createShow(m2, h2, "2026-12-10 19:00");
        createShow(m3, h1, "2026-12-10 21:30");
    }

    @Override
    public List<Show> getAvailableShows() {
        return Collections.unmodifiableList(shows);
    }

    @Override
    public List<Show> searchShows(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAvailableShows();
        }
        String query = keyword.trim().toLowerCase(Locale.ROOT);
        List<Show> matches = new ArrayList<>();
        for (Show show : shows) {
            if (show.getMovie().getTitle().toLowerCase(Locale.ROOT).contains(query)
                    || show.getMovie().getGenre().toLowerCase(Locale.ROOT).contains(query)
                    || show.getHall().getName().toLowerCase(Locale.ROOT).contains(query)
                    || show.getShowTime().toLowerCase(Locale.ROOT).contains(query)) {
                matches.add(show);
            }
        }
        return Collections.unmodifiableList(matches);
    }

    @Override
    public List<Movie> getMovies() {
        return Collections.unmodifiableList(movies);
    }

    @Override
    public List<CinemaHall> getHalls() {
        return Collections.unmodifiableList(halls);
    }

    @Override
    public List<Booking> getAllBookings() {
        return Collections.unmodifiableList(bookings);
    }

    @Override
    public double previewTotalPrice(Customer customer, String showId, List<String> seatCodes)
            throws BookingException, SeatUnavailableException {
        Show show = findShowOrThrow(showId);
        List<Seat> seats = validateAndResolveSeats(customer, show, seatCodes);
        return calculateDiscountedTotal(customer, show, seats);
    }

    @Override
    public Booking bookTickets(Customer customer, String showId, List<String> seatCodes)
            throws BookingException, SeatUnavailableException {
        return bookTickets(customer, showId, seatCodes, new CashPayment());
    }

    @Override
    public Booking bookTickets(Customer customer, String showId, List<String> seatCodes,
                               PaymentMethod paymentMethod)
            throws BookingException, SeatUnavailableException {
        if (paymentMethod == null) {
            throw new BookingException("Payment method must not be null.");
        }
        Show show = findShowOrThrow(showId);
        List<Seat> seats = validateAndResolveSeats(customer, show, seatCodes);
        double totalPrice = calculateDiscountedTotal(customer, show, seats);
        String receipt = paymentMethod.pay(totalPrice);

        // All seats and payment are validated before mutating state to guarantee atomic booking.
        for (Seat seat : seats) {
            seat.book();
        }

        String bookingId = String.format("B%03d", nextBookingId++);
        Booking booking = new Booking(bookingId, customer, show, seats, totalPrice, paymentMethod, receipt);
        bookings.add(booking);
        return booking;
    }

    @Override
    public double cancelBooking(String bookingId, String reason) throws BookingException {
        if (bookingId == null || bookingId.isBlank()) {
            throw new BookingException("Booking ID must not be null or blank.");
        }
        String target = bookingId.trim();
        for (Booking booking : bookings) {
            if (booking.getBookingId().equalsIgnoreCase(target)) {
                return booking.cancel(reason);
            }
        }
        throw new BookingException("Booking not found: " + target);
    }

    @Override
    public Movie addMovie(String title, String genre, int durationMinutes, double basePrice)
            throws BookingException {
        try {
            return createMovie(title, genre, durationMinutes, basePrice);
        } catch (IllegalArgumentException e) {
            throw new BookingException(e.getMessage());
        }
    }

    @Override
    public CinemaHall addHall(String name, int rows, int cols) throws BookingException {
        try {
            return createHall(name, rows, cols);
        } catch (IllegalArgumentException e) {
            throw new BookingException(e.getMessage());
        }
    }

    @Override
    public CinemaHall updateHall(String hallId, String name, int rows, int cols) throws BookingException {
        CinemaHall hall = findHallById(hallId);
        if (hall == null) {
            throw new BookingException("Cinema hall not found: " + hallId);
        }
        boolean layoutChanged = (hall.getRows() != rows || hall.getCols() != cols);
        if (layoutChanged) {
            for (Show show : shows) {
                if (show.getHall().getHallId().equals(hall.getHallId()) && hasActiveBookings(show)) {
                    throw new BookingException(
                            "Cannot resize hall " + hall.getHallId()
                                    + " because show " + show.getShowId() + " has active bookings.");
                }
            }
        }
        try {
            hall.updateDetails(name, rows, cols);
        } catch (IllegalArgumentException e) {
            throw new BookingException(e.getMessage());
        }
        if (layoutChanged) {
            for (Show show : shows) {
                if (show.getHall().getHallId().equals(hall.getHallId())) {
                    show.rebuildSeats();
                }
            }
        }
        return hall;
    }

    @Override
    public Show addShow(String movieId, String hallId, String showTime) throws BookingException {
        Movie movie = findMovieById(movieId);
        if (movie == null) {
            throw new BookingException("Movie not found: " + movieId);
        }
        CinemaHall hall = findHallById(hallId);
        if (hall == null) {
            throw new BookingException("Cinema hall not found: " + hallId);
        }
        try {
            return createShow(movie, hall, showTime);
        } catch (IllegalArgumentException e) {
            throw new BookingException(e.getMessage());
        }
    }

    @Override
    public Show updateShow(String showId, String movieId, String hallId, String showTime)
            throws BookingException {
        Show show = findShowOrThrow(showId);
        Movie movie = findMovieById(movieId);
        if (movie == null) {
            throw new BookingException("Movie not found: " + movieId);
        }
        CinemaHall hall = findHallById(hallId);
        if (hall == null) {
            throw new BookingException("Cinema hall not found: " + hallId);
        }
        if (hasActiveBookings(show) && !show.getHall().getHallId().equals(hall.getHallId())) {
            throw new BookingException(
                    "Cannot change hall for show " + show.getShowId() + " because it has active bookings.");
        }
        try {
            show.updateSchedule(movie, hall, showTime);
            return show;
        } catch (IllegalArgumentException e) {
            throw new BookingException(e.getMessage());
        }
    }

    @Override
    public void removeShow(String showId) throws BookingException {
        Show show = findShowOrThrow(showId);
        if (hasActiveBookings(show)) {
            throw new BookingException(
                    "Cannot remove show " + show.getShowId() + " because it has active bookings.");
        }
        shows.remove(show);
    }

    private boolean hasActiveBookings(Show show) {
        for (Booking booking : bookings) {
            if (booking.getShow().getShowId().equals(show.getShowId()) && !booking.isCancelled()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public double getTotalRevenue() {
        double revenue = 0.0;
        for (Booking booking : bookings) {
            if (booking.isCancelled()) {
                revenue += (booking.getTotalPrice() - booking.getRefundAmount());
            } else {
                revenue += booking.getTotalPrice();
            }
        }
        return revenue;
    }

    private Movie createMovie(String title, String genre, int durationMinutes, double basePrice) {
        String movieId = String.format("M%03d", nextMovieId++);
        Movie movie = new Movie(movieId, title, genre, durationMinutes, basePrice);
        movies.add(movie);
        return movie;
    }

    private CinemaHall createHall(String name, int rows, int cols) {
        String hallId = String.format("H%03d", nextHallId++);
        CinemaHall hall = new CinemaHall(hallId, name, rows, cols);
        halls.add(hall);
        return hall;
    }

    private Show createShow(Movie movie, CinemaHall hall, String showTime) {
        String showId = String.format("S%03d", nextShowId++);
        Show show = new Show(showId, movie, hall, showTime);
        shows.add(show);
        return show;
    }

    private Movie findMovieById(String movieId) {
        if (movieId == null || movieId.isBlank()) {
            return null;
        }
        String target = movieId.trim();
        for (Movie movie : movies) {
            if (movie.getMovieId().equalsIgnoreCase(target)) {
                return movie;
            }
        }
        return null;
    }

    private CinemaHall findHallById(String hallId) {
        if (hallId == null || hallId.isBlank()) {
            return null;
        }
        String target = hallId.trim();
        for (CinemaHall hall : halls) {
            if (hall.getHallId().equalsIgnoreCase(target)) {
                return hall;
            }
        }
        return null;
    }

    private Show findShowOrThrow(String showId) throws BookingException {
        if (showId == null || showId.isBlank()) {
            throw new BookingException("Show ID must not be null or blank.");
        }
        String target = showId.trim();
        for (Show show : shows) {
            if (show.getShowId().equalsIgnoreCase(target)) {
                return show;
            }
        }
        throw new BookingException("Show not found: " + target);
    }

    private List<Seat> validateAndResolveSeats(Customer customer, Show show, List<String> seatCodes)
            throws BookingException, SeatUnavailableException {
        if (customer == null) {
            throw new BookingException("Customer must not be null.");
        }
        if (seatCodes == null || seatCodes.isEmpty()) {
            throw new BookingException("At least one seat code must be selected.");
        }

        List<Seat> resolvedSeats = new ArrayList<>(seatCodes.size());
        Set<String> seenCodes = new HashSet<>();
        for (String code : seatCodes) {
            if (code == null || code.isBlank()) {
                throw new BookingException("Seat code must not be null or blank.");
            }
            String normalized = code.trim().toUpperCase(Locale.ROOT);
            if (!seenCodes.add(normalized)) {
                throw new BookingException("Duplicate seat code selected: " + normalized);
            }
            Seat seat = show.getSeat(normalized);
            if (seat == null) {
                throw new BookingException("Seat " + normalized + " does not exist in show " + show.getShowId() + ".");
            }
            if (seat.isBooked()) {
                throw new SeatUnavailableException("Seat " + seat.getSeatCode() + " is already booked.");
            }
            resolvedSeats.add(seat);
        }
        return resolvedSeats;
    }

    private double calculateDiscountedTotal(Customer customer, Show show, List<Seat> seats) {
        double basePrice = show.getMovie().getBasePrice();
        double subtotal = 0.0;
        for (Seat seat : seats) {
            subtotal += seat.calculatePrice(basePrice);
        }
        return subtotal * (1.0 - customer.getDiscountRate());
    }
}
