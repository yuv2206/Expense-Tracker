package com.expensetracker.exception;

/**
 * Custom checked exception thrown when a transaction fails validation rules.
 */
public class InvalidTransactionException extends Exception {
    public InvalidTransactionException(String message) {
        super(message);
    }

    public InvalidTransactionException(String message, Throwable cause) {
        super(message, cause);
    }
}
