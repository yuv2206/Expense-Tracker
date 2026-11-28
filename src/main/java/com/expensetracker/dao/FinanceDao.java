package com.expensetracker.dao;

import com.expensetracker.model.Budget;
import com.expensetracker.model.Transaction;

import java.util.List;
import java.util.Optional;

/**
 * Data Access Object (DAO) interface for persisting transactions and budgets.
 */
public interface FinanceDao {
    void initSchema();

    void insertTransaction(Transaction transaction);

    void updateTransaction(Transaction transaction);

    boolean deleteTransaction(String id);

    List<Transaction> findAllTransactions();

    void saveBudget(Budget budget);

    void deleteBudget(String category);

    Optional<Budget> findBudgetByCategory(String category);

    List<Budget> findAllBudgets();

    void replaceAllWithSeedData(List<Transaction> transactions, List<Budget> budgets);
}
