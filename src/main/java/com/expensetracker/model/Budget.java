package com.expensetracker.model;

/**
 * Represents a monthly spending budget for a category.
 */
public class Budget extends AbstractRecord {
    private static final long serialVersionUID = 1L;

    private double monthlyLimit;

    public Budget(String category, double monthlyLimit) {
        super(category.toLowerCase(), category);
        this.monthlyLimit = monthlyLimit;
    }

    public double getMonthlyLimit() {
        return monthlyLimit;
    }

    public void setMonthlyLimit(double monthlyLimit) {
        this.monthlyLimit = monthlyLimit;
    }

    @Override
    public String getRecordTypeLabel() {
        return "Budget";
    }

    @Override
    public double getSignedAmount() {
        return monthlyLimit;
    }

    @Override
    public String getSummaryLine() {
        return String.format("%s: $%,.2f / month", category, monthlyLimit);
    }
}
