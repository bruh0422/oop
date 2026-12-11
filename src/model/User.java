package model;

import java.io.Serializable;

/**
 * Abstract base class representing a system user.
 * Demonstrates abstraction, encapsulation, and polymorphism via role and discount calculation.
 */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String userId;
    private final String name;

    protected User(String userId, String name) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID must not be null or blank.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("User name must not be null or blank.");
        }
        this.userId = userId.trim();
        this.name = name.trim();
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public abstract String getRole();

    public abstract double getDiscountRate();
}
