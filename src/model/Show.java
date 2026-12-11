package model;

import java.io.Serializable;

/**
 * Represents a scheduled movie screening in a cinema hall.
 * Demonstrates composition by owning and managing its own 2D grid of {@link Seat} instances.
 */
public class Show implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String showId;
    private Movie movie;
    private CinemaHall hall;
    private String showTime;
    private Seat[][] seats;

    public Show(String showId, Movie movie, CinemaHall hall, String showTime) {
        if (showId == null || showId.isBlank()) {
            throw new IllegalArgumentException("Show ID must not be null or blank.");
        }
        if (movie == null) {
            throw new IllegalArgumentException("Movie must not be null.");
        }
        if (hall == null) {
            throw new IllegalArgumentException("CinemaHall must not be null.");
        }
        if (showTime == null || showTime.isBlank()) {
            throw new IllegalArgumentException("Show time must not be null or blank.");
        }
        this.showId = showId.trim();
        this.movie = movie;
        this.hall = hall;
        this.showTime = showTime.trim();
        this.seats = buildSeatGrid(hall);
    }

    private Seat[][] buildSeatGrid(CinemaHall targetHall) {
        int rows = targetHall.getRows();
        int cols = targetHall.getCols();
        Seat[][] grid = new Seat[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                String seatCode = "" + (char) ('A' + r) + (c + 1);
                // Last row is designated as VIP seating; earlier rows are Regular seating.
                grid[r][c] = (r == rows - 1) ? new VipSeat(seatCode) : new RegularSeat(seatCode);
            }
        }
        return grid;
    }

    /**
     * Updates the scheduled movie, cinema hall, and show time.
     * Rebuilds the composed seat grid if the cinema hall changes.
     */
    public void updateSchedule(Movie newMovie, CinemaHall newHall, String newShowTime) {
        if (newMovie == null) {
            throw new IllegalArgumentException("Movie must not be null.");
        }
        if (newHall == null) {
            throw new IllegalArgumentException("CinemaHall must not be null.");
        }
        if (newShowTime == null || newShowTime.isBlank()) {
            throw new IllegalArgumentException("Show time must not be null or blank.");
        }
        this.movie = newMovie;
        this.showTime = newShowTime.trim();
        if (!this.hall.getHallId().equals(newHall.getHallId())) {
            this.hall = newHall;
            this.seats = buildSeatGrid(newHall);
        }
    }

    /**
     * Rebuilds the composed seat grid based on the current cinema hall's dimensions.
     */
    public void rebuildSeats() {
        this.seats = buildSeatGrid(this.hall);
    }

    public String getShowId() {
        return showId;
    }

    public Movie getMovie() {
        return movie;
    }

    public CinemaHall getHall() {
        return hall;
    }

    public String getShowTime() {
        return showTime;
    }

    public Seat[][] getSeats() {
        return seats;
    }

    /**
     * Looks up a seat by its code (case-insensitive). Returns {@code null} if not found.
     */
    public Seat getSeat(String seatCode) {
        if (seatCode == null || seatCode.isBlank()) {
            return null;
        }
        String normalized = seatCode.trim();
        for (Seat[] row : seats) {
            for (Seat seat : row) {
                if (seat.getSeatCode().equalsIgnoreCase(normalized)) {
                    return seat;
                }
            }
        }
        return null;
    }

    public int getAvailableSeatCount() {
        int available = 0;
        for (Seat[] row : seats) {
            for (Seat seat : row) {
                if (!seat.isBooked()) {
                    available++;
                }
            }
        }
        return available;
    }

    public int getTotalSeatCount() {
        return hall.getRows() * hall.getCols();
    }

    @Override
    public String toString() {
        return String.format("[%s] %s | %s | %s (%d/%d seats available)",
                showId, movie.getTitle(), hall.getName(), showTime,
                getAvailableSeatCount(), getTotalSeatCount());
    }
}
