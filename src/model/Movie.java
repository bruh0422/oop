package model;

import java.io.Serializable;

/**
 * Immutable value-like entity representing a movie screening in the cinema.
 */
public class Movie implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String movieId;
    private final String title;
    private final String genre;
    private final int durationMinutes;
    private final double basePrice;

    public Movie(String movieId, String title, String genre, int durationMinutes, double basePrice) {
        if (movieId == null || movieId.isBlank()) {
            throw new IllegalArgumentException("Movie ID must not be null or blank.");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Movie title must not be null or blank.");
        }
        if (genre == null || genre.isBlank()) {
            throw new IllegalArgumentException("Movie genre must not be null or blank.");
        }
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Duration must be greater than 0 minutes.");
        }
        if (basePrice <= 0) {
            throw new IllegalArgumentException("Base price must be greater than 0.");
        }
        this.movieId = movieId.trim();
        this.title = title.trim();
        this.genre = genre.trim();
        this.durationMinutes = durationMinutes;
        this.basePrice = basePrice;
    }

    public String getMovieId() {
        return movieId;
    }

    public String getTitle() {
        return title;
    }

    public String getGenre() {
        return genre;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public double getBasePrice() {
        return basePrice;
    }

    @Override
    public String toString() {
        return String.format("%s (%s, %d min) - $%.2f", title, genre, durationMinutes, basePrice);
    }
}
