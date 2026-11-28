package com.expensetracker.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Represents an income or expense transaction record.
 */
public class Transaction extends AbstractRecord implements Comparable<Transaction> {
    private static final long serialVersionUID = 1L;

    private LocalDate date;
    private TransactionType type;
    private String description;
    private double amount;

    public Transaction(LocalDate date, TransactionType type, String category, String description, double amount) {
        this(null, date, type, category, description, amount);
    }

    public Transaction(String id, LocalDate date, TransactionType type, String category, String description, double amount) {
        super(id, category);
        this.date = Objects.requireNonNull(date, "Date is required");
        this.type = Objects.requireNonNull(type, "Type is required");
        this.description = description == null ? "" : description.trim();
        this.amount = amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = Objects.requireNonNull(date, "Date is required");
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = Objects.requireNonNull(type, "Type is required");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    @Override
    public String getRecordTypeLabel() {
        return type.getLabel();
    }

    @Override
    public double getSignedAmount() {
        return type == TransactionType.INCOME ? amount : -amount;
    }

    @Override
    public String getSummaryLine() {
        return String.format("%s | %-7s | %-14s | $%,8.2f | %s",
                date, type.name(), category, amount, description);
    }

    @Override
    public int compareTo(Transaction other) {
        int cmp = other.date.compareTo(this.date);
        return cmp != 0 ? cmp : this.id.compareTo(other.id);
    }
}
