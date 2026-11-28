package com.expensetracker.model;

/**
 * Contract for financial records that can produce a summary representation.
 */
public interface Summarizable {
    String getSummaryLine();
    double getSignedAmount();
}
