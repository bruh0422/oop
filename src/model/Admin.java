package model;

/**
 * Represents a cinema administrator responsible for managing movies and shows.
 */
public class Admin extends User {
    private static final long serialVersionUID = 1L;

    public Admin(String userId, String name) {
        super(userId, name);
    }

    @Override
    public String getRole() {
        return "Admin";
    }

    @Override
    public double getDiscountRate() {
        return 0.0;
    }
}
