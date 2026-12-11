package model;

/**
 * Represents a cinema customer who may hold VIP membership for ticket discounts.
 */
public class Customer extends User {
    private static final long serialVersionUID = 1L;

    private final boolean vipMember;

    public Customer(String userId, String name, boolean vipMember) {
        super(userId, name);
        this.vipMember = vipMember;
    }

    public boolean isVipMember() {
        return vipMember;
    }

    @Override
    public String getRole() {
        return vipMember ? "VIP Customer" : "Customer";
    }

    @Override
    public double getDiscountRate() {
        return vipMember ? 0.10 : 0.0;
    }
}
