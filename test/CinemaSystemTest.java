import exception.BookingException;
import exception.SeatUnavailableException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import model.Admin;
import model.Booking;
import model.CinemaHall;
import model.Customer;
import model.Movie;
import model.RegularSeat;
import model.Seat;
import model.Show;
import model.VipSeat;
import payment.CashPayment;
import payment.CreditCardPayment;
import payment.MobilePayment;
import payment.PaymentMethod;
import service.CinemaSystem;
import service.DataStorage;

/**
 * Pure Java assertion-based test suite for the Cinema Hall Booking & Management System.
 * Run with assertions enabled: {@code java -ea -cp out CinemaSystemTest}
 */
public class CinemaSystemTest {

    private static final double EPSILON = 1e-6;

    public static void main(String[] args) throws Exception {
        testConstructorValidation();
        testPolymorphicPricingAndVipDiscount();
        testAtomicBookingAndDoubleBookingPrevention();
        testCancellationRefundSeatReleaseAndDuplicateCancel();
        testAdminMaintenanceAndActiveBookingProtection();
        testDataStorageRoundTripPersistence();
        testPaymentMethodsAndPolymorphicRefund();
        testHallCreationAndEditing();
        System.out.println("ALL TESTS PASSED (8/8 test groups)");
    }

    private static void testConstructorValidation() {
        assertThrows(IllegalArgumentException.class,
                () -> new Movie("", "Title", "Drama", 100, 10.0),
                "Blank movie ID should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new Movie("M1", "  ", "Drama", 100, 10.0),
                "Blank movie title should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new Movie("M1", "Title", null, 100, 10.0),
                "Null movie genre should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new Movie("M1", "Title", "Drama", 0, 10.0),
                "Non-positive duration should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new Movie("M1", "Title", "Drama", 100, -5.0),
                "Non-positive basePrice should fail");

        assertThrows(IllegalArgumentException.class,
                () -> new CinemaHall("", "Hall 1", 4, 5),
                "Blank hall ID should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new CinemaHall("H1", " ", 4, 5),
                "Blank hall name should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new CinemaHall("H1", "Hall 1", 0, 5),
                "Rows < 1 should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new CinemaHall("H1", "Hall 1", 27, 5),
                "Rows > 26 should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new CinemaHall("H1", "Hall 1", 4, 0),
                "Cols < 1 should fail");

        assertThrows(IllegalArgumentException.class,
                () -> new Customer("", "Alice", false),
                "Blank customer ID should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new Customer("U1", null, true),
                "Null customer name should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new Admin(" ", "Bob"),
                "Blank admin ID should fail");

        assertThrows(IllegalArgumentException.class,
                () -> new RegularSeat(""),
                "Blank RegularSeat code should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new VipSeat(null),
                "Null VipSeat code should fail");
    }

    private static void testPolymorphicPricingAndVipDiscount() throws Exception {
        Seat regular = new RegularSeat("A1");
        Seat vip = new VipSeat("D1");
        assert "Regular".equals(regular.getSeatType()) : "Expected Regular seat type";
        assert "VIP".equals(vip.getSeatType()) : "Expected VIP seat type";
        assertClose(10.0, regular.calculatePrice(10.0), "RegularSeat should be 1.0x basePrice");
        assertClose(15.0, vip.calculatePrice(10.0), "VipSeat should be 1.5x basePrice");

        Customer regularCustomer = new Customer("C001", "Alice", false);
        Customer vipCustomer = new Customer("C002", "Bob", true);
        Admin admin = new Admin("A001", "Carol");

        assert "Customer".equals(regularCustomer.getRole());
        assertClose(0.0, regularCustomer.getDiscountRate(), "Non-VIP discount should be 0%");
        assert "VIP Customer".equals(vipCustomer.getRole());
        assertClose(0.10, vipCustomer.getDiscountRate(), "VIP discount should be 10%");
        assert "Admin".equals(admin.getRole());
        assertClose(0.0, admin.getDiscountRate(), "Admin discount should be 0%");

        CinemaSystem system = new CinemaSystem();
        system.seedSampleData();
        // First seeded show: Interstellar ($15.00), Hall 1 (4x6 -> row A..C Regular, row D VIP)
        Show show = system.getAvailableShows().get(0);
        List<String> mixedSeats = Arrays.asList("A1", "D1"); // 15.00 + 22.50 = 37.50

        double regularPreview = system.previewTotalPrice(regularCustomer, show.getShowId(), mixedSeats);
        assertClose(37.50, regularPreview, "Regular customer mixed seats total should be $37.50");

        double vipPreview = system.previewTotalPrice(vipCustomer, show.getShowId(), mixedSeats);
        assertClose(33.75, vipPreview, "VIP customer mixed seats total (10% off) should be $33.75");

        Booking vipBooking = system.bookTickets(vipCustomer, show.getShowId(), mixedSeats);
        assertClose(33.75, vipBooking.getTotalPrice(), "Booked totalPrice should match VIP preview");
    }

    private static void testAtomicBookingAndDoubleBookingPrevention() throws Exception {
        CinemaSystem system = new CinemaSystem();
        system.seedSampleData();
        Show show = system.getAvailableShows().get(0);
        int initialAvailable = show.getAvailableSeatCount();
        Customer alice = new Customer("C001", "Alice", false);
        Customer bob = new Customer("C002", "Bob", true);

        Booking first = system.bookTickets(alice, show.getShowId(), Arrays.asList("A1", "A2"));
        assert first != null;
        assert show.getAvailableSeatCount() == initialAvailable - 2 : "Two seats should be marked booked";
        assert show.getSeat("A1").isBooked();
        assert show.getSeat("A2").isBooked();

        // Multi-seat request where A2 is already booked: A3 and A4 must remain unbooked (atomic)
        assertThrows(SeatUnavailableException.class,
                () -> system.bookTickets(bob, show.getShowId(), Arrays.asList("A3", "A2", "A4")),
                "Booking overlapping already-booked seat should throw SeatUnavailableException");

        assert !show.getSeat("A3").isBooked() : "A3 must NOT be booked on failed atomic transaction";
        assert !show.getSeat("A4").isBooked() : "A4 must NOT be booked on failed atomic transaction";
        assert show.getAvailableSeatCount() == initialAvailable - 2 : "Available count must remain unchanged";
        assert system.getAllBookings().size() == 1 : "Failed booking must not be recorded";

        // Single-seat double booking check
        assertThrows(SeatUnavailableException.class,
                () -> system.bookTickets(bob, show.getShowId(), Collections.singletonList("A1")),
                "Single already-booked seat should throw SeatUnavailableException");
    }

    private static void testCancellationRefundSeatReleaseAndDuplicateCancel() throws Exception {
        CinemaSystem system = new CinemaSystem();
        system.seedSampleData();
        Show show = system.getAvailableShows().get(1); // Spirited Away ($12.00)
        int initialAvailable = show.getAvailableSeatCount();
        Customer customer = new Customer("C003", "Diana", false);

        Booking booking = system.bookTickets(customer, show.getShowId(), Arrays.asList("B1", "B2"));
        double paid = booking.getTotalPrice();
        assertClose(24.00, paid, "Two regular seats at $12.00 should cost $24.00");
        assert show.getAvailableSeatCount() == initialAvailable - 2;

        double refund = system.cancelBooking(booking.getBookingId(), "Schedule conflict");
        assertClose(paid * 0.80, refund, "Refund should be 80% of total paid");
        assert booking.isCancelled() : "Booking should be marked cancelled";
        assertClose(refund, booking.getRefundAmount(), "Stored refundAmount should match returned refund");
        assert "Schedule conflict".equals(booking.getCancelReason());

        // Seats should be released and available for re-booking
        assert !show.getSeat("B1").isBooked() : "B1 should be released after cancellation";
        assert !show.getSeat("B2").isBooked() : "B2 should be released after cancellation";
        assert show.getAvailableSeatCount() == initialAvailable : "Available count should be restored";

        // Retained 20% cancellation fee counts toward total revenue
        assertClose(paid - refund, system.getTotalRevenue(), "Revenue should retain 20% cancellation fee");

        // Duplicate cancellation must throw BookingException
        assertThrows(BookingException.class,
                () -> system.cancelBooking(booking.getBookingId(), "Again"),
                "Duplicate cancellation should throw BookingException");

        // Released seats can be booked again
        Booking rebooked = system.bookTickets(customer, show.getShowId(), Collections.singletonList("B1"));
        assert rebooked != null && show.getSeat("B1").isBooked();
    }

    private static void testAdminMaintenanceAndActiveBookingProtection() throws Exception {
        CinemaSystem system = new CinemaSystem();
        system.seedSampleData();
        int initialMovies = system.getMovies().size();
        int initialShows = system.getAvailableShows().size();

        Movie newMovie = system.addMovie("Dune", "Sci-Fi", 155, 16.00);
        assert system.getMovies().size() == initialMovies + 1;

        String hallId1 = system.getHalls().get(0).getHallId();
        String hallId2 = system.getHalls().get(1).getHallId();
        Show newShow = system.addShow(newMovie.getMovieId(), hallId1, "2026-12-12 20:00");
        assert system.getAvailableShows().size() == initialShows + 1;

        // Updating movie, hall, and showTime when no active bookings exist should succeed and rebuild seats
        Movie altMovie = system.getMovies().get(0);
        system.updateShow(newShow.getShowId(), altMovie.getMovieId(), hallId2, "2026-12-12 21:15");
        assert newShow.getMovie().getMovieId().equals(altMovie.getMovieId());
        assert newShow.getHall().getHallId().equals(hallId2);
        assert "2026-12-12 21:15".equals(newShow.getShowTime());
        assert newShow.getTotalSeatCount() == system.getHalls().get(1).getRows() * system.getHalls().get(1).getCols();

        Customer customer = new Customer("C004", "Evan", false);
        Booking activeBooking = system.bookTickets(customer, newShow.getShowId(), Collections.singletonList("C1"));

        // Updating showTime on a show with active bookings should succeed and preserve booked seats
        system.updateShow(newShow.getShowId(), newMovie.getMovieId(), hallId2, "2026-12-12 22:00");
        assert "2026-12-12 22:00".equals(newShow.getShowTime());
        assert newShow.getSeat("C1").isBooked() : "Booked seat must remain booked after time update";

        // Changing hall on a show with active bookings must be blocked
        assertThrows(BookingException.class,
                () -> system.updateShow(newShow.getShowId(), newMovie.getMovieId(), hallId1, "2026-12-12 22:00"),
                "Changing hall on a show with active bookings should throw BookingException");

        // Removing show with active booking must be blocked
        assertThrows(BookingException.class,
                () -> system.removeShow(newShow.getShowId()),
                "Removing a show with active bookings should throw BookingException");
        assert system.getAvailableShows().size() == initialShows + 1;

        // After cancelling the active booking, removal should succeed
        system.cancelBooking(activeBooking.getBookingId(), "Show rescheduled");
        system.removeShow(newShow.getShowId());
        assert system.getAvailableShows().size() == initialShows : "Show should be removed once no active bookings remain";
    }

    private static void testDataStorageRoundTripPersistence() throws Exception {
        CinemaSystem original = new CinemaSystem();
        original.seedSampleData();
        Customer customer = new Customer("C005", "Frank", true);
        Show show = original.getAvailableShows().get(0);
        Booking b1 = original.bookTickets(customer, show.getShowId(), Arrays.asList("A1", "D1"));
        Booking b2 = original.bookTickets(customer, show.getShowId(), Collections.singletonList("A2"));
        original.cancelBooking(b2.getBookingId(), "Changed plans");

        Path tempFile = Files.createTempFile("cinema_system_test_", ".ser");
        try {
            DataStorage.save(original, tempFile.toString());
            CinemaSystem loaded = DataStorage.load(tempFile.toString());

            assert loaded != null : "Loaded CinemaSystem must not be null";
            assert loaded.getMovies().size() == original.getMovies().size() : "Movie count mismatch";
            assert loaded.getHalls().size() == original.getHalls().size() : "Hall count mismatch";
            assert loaded.getAvailableShows().size() == original.getAvailableShows().size() : "Show count mismatch";
            assert loaded.getAllBookings().size() == original.getAllBookings().size() : "Booking count mismatch";
            assertClose(original.getTotalRevenue(), loaded.getTotalRevenue(), "Total revenue mismatch after reload");

            Show loadedShow = loaded.getAvailableShows().get(0);
            assert loadedShow.getSeat("A1").isBooked() : "A1 should remain booked after reload";
            assert loadedShow.getSeat("D1").isBooked() : "D1 should remain booked after reload";
            assert !loadedShow.getSeat("A2").isBooked() : "Cancelled seat A2 should remain released after reload";

            Booking loadedB1 = loaded.getAllBookings().get(0);
            assert loadedB1.getBookingId().equals(b1.getBookingId());
            assert !loadedB1.isCancelled();
        } finally {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
                // Best-effort cleanup
            }
        }
    }

    private static void testPaymentMethodsAndPolymorphicRefund() throws Exception {
        // Validation checks for card & mobile payment
        assertThrows(IllegalArgumentException.class,
                () -> new CreditCardPayment("1234"),
                "Too-short credit card number should fail");
        assertThrows(IllegalArgumentException.class,
                () -> new MobilePayment("LINE Pay", "   "),
                "Blank mobile payment account should fail");

        PaymentMethod card = new CreditCardPayment("4111-2222-3333-4321");
        assert "Credit Card (****-4321)".equals(card.getMethodName()) : "Card should be masked to last 4 digits";
        PaymentMethod mobile = new MobilePayment("LINE Pay", "alice_01");
        assert "LINE Pay (alice_01)".equals(mobile.getMethodName());
        PaymentMethod cash = new CashPayment();
        assert "Cash".equals(cash.getMethodName());

        CinemaSystem system = new CinemaSystem();
        system.seedSampleData();
        Show show = system.getAvailableShows().get(0);
        Customer alice = new Customer("C006", "Alice", false);

        Booking cardBooking = system.bookTickets(alice, show.getShowId(), Collections.singletonList("A1"), card);
        assert cardBooking.getPaymentMethod() instanceof CreditCardPayment;
        assert cardBooking.getPaymentReceipt().contains("****-4321");

        Booking mobileBooking = system.bookTickets(alice, show.getShowId(), Collections.singletonList("A2"), mobile);
        assert mobileBooking.getPaymentMethod() instanceof MobilePayment;
        assert mobileBooking.getPaymentReceipt().contains("LINE Pay (alice_01)");

        system.cancelBooking(cardBooking.getBookingId(), "Refund test");
        assert cardBooking.getRefundReceipt() != null && cardBooking.getRefundReceipt().contains("****-4321");

        // Serialization round-trip preserves polymorphic PaymentMethod
        Path tempFile = Files.createTempFile("cinema_payment_test_", ".ser");
        try {
            DataStorage.save(system, tempFile.toString());
            CinemaSystem loaded = DataStorage.load(tempFile.toString());
            Booking reloadedCardBooking = loaded.getAllBookings().get(0);
            assert "Credit Card (****-4321)".equals(reloadedCardBooking.getPaymentMethod().getMethodName());
            assert reloadedCardBooking.getRefundReceipt().contains("****-4321");
        } finally {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
                // Best-effort cleanup
            }
        }
    }

    private static void testHallCreationAndEditing() throws Exception {
        CinemaSystem system = new CinemaSystem();
        system.seedSampleData();
        int initialHalls = system.getHalls().size();

        CinemaHall newHall = system.addHall("Hall 3 (Dolby)", 5, 8);
        assert "H003".equals(newHall.getHallId()) : "New hall ID should increment from H003";
        assert system.getHalls().size() == initialHalls + 1;

        assertThrows(BookingException.class,
                () -> system.addHall("Bad Hall", 0, 5),
                "Rows < 1 should throw BookingException");
        assertThrows(BookingException.class,
                () -> system.addHall("Bad Hall", 27, 5),
                "Rows > 26 should throw BookingException");
        assertThrows(BookingException.class,
                () -> system.addHall("Bad Hall", 4, 0),
                "Cols < 1 should throw BookingException");

        Movie movie = system.getMovies().get(0);
        Show show = system.addShow(movie.getMovieId(), newHall.getHallId(), "2026-12-14 19:30");
        assert show.getTotalSeatCount() == 40;

        // Resizing hall when no active bookings exist should succeed and rebuild show seats
        system.updateHall(newHall.getHallId(), "Hall 3 (Dolby VIP)", 3, 4);
        assert "Hall 3 (Dolby VIP)".equals(newHall.getName());
        assert show.getTotalSeatCount() == 12 : "Show seat grid should rebuild after hall resize";

        // Book a seat in the new hall
        Customer customer = new Customer("C007", "Grace", false);
        system.bookTickets(customer, show.getShowId(), Collections.singletonList("A1"));

        // Renaming hall with active bookings is allowed and preserves booked seats
        system.updateHall(newHall.getHallId(), "Hall 3 (Renamed)", 3, 4);
        assert "Hall 3 (Renamed)".equals(newHall.getName());
        assert show.getSeat("A1").isBooked() : "Booked seat must remain booked after hall rename";

        // Resizing hall with active bookings must be blocked
        assertThrows(BookingException.class,
                () -> system.updateHall(newHall.getHallId(), "Hall 3 (Renamed)", 4, 4),
                "Resizing a hall with active bookings should throw BookingException");
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void assertThrows(Class<? extends Throwable> expectedType,
                                     ThrowingRunnable action,
                                     String message) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                return;
            }
            throw new AssertionError(message + " (expected " + expectedType.getSimpleName()
                    + ", got " + t.getClass().getSimpleName() + ": " + t.getMessage() + ")", t);
        }
        throw new AssertionError(message + " (expected " + expectedType.getSimpleName() + ", but nothing was thrown)");
    }

    private static void assertClose(double expected, double actual, String message) {
        assert Math.abs(expected - actual) <= EPSILON
                : message + " (expected=" + expected + ", actual=" + actual + ")";
    }
}
