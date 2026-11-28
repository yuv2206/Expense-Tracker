package com.expensetracker.exception;

/**
 * Custom unchecked exception for database or file persistence errors.
 */
public class FinanceStorageException extends RuntimeException {
    public FinanceStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
