package com.pos.model;

/**
 * Cashier user - can process sales, handle refunds,
 * and view own sales history.
 */
public class Cashier extends User {

    public Cashier() {
        setRole("cashier");
    }

    public Cashier(int id, String username, String password, String fullName, boolean isActive) {
        super(id, username, password, fullName, "cashier", isActive);
    }

    @Override
    public String getDashboard() {
        return "cashier";
    }
}
