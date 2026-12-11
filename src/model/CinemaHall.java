package model;

import java.io.Serializable;

/**
 * Represents a physical cinema hall with a fixed row-by-column seating layout.
 */
public class CinemaHall implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String hallId;
    private String name;
    private int rows;
    private int cols;

    public CinemaHall(String hallId, String name, int rows, int cols) {
        if (hallId == null || hallId.isBlank()) {
            throw new IllegalArgumentException("Hall ID must not be null or blank.");
        }
        validateDetails(name, rows, cols);
        this.hallId = hallId.trim();
        this.name = name.trim();
        this.rows = rows;
        this.cols = cols;
    }

    /**
     * Updates the hall name and seating dimensions.
     */
    public void updateDetails(String newName, int newRows, int newCols) {
        validateDetails(newName, newRows, newCols);
        this.name = newName.trim();
        this.rows = newRows;
        this.cols = newCols;
    }

    private static void validateDetails(String name, int rows, int cols) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Hall name must not be null or blank.");
        }
        if (rows < 1 || rows > 26) {
            throw new IllegalArgumentException("Rows must be between 1 and 26.");
        }
        if (cols < 1) {
            throw new IllegalArgumentException("Columns must be at least 1.");
        }
    }

    public String getHallId() {
        return hallId;
    }

    public String getName() {
        return name;
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    @Override
    public String toString() {
        return String.format("%s (%dx%d)", name, rows, cols);
    }
}
