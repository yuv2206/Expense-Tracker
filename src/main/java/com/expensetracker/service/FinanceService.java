package com.expensetracker.service;

import com.expensetracker.dao.FinanceDao;
import com.expensetracker.exception.FinanceStorageException;
import com.expensetracker.exception.InvalidTransactionException;
import com.expensetracker.model.Budget;
import com.expensetracker.model.Transaction;
import com.expensetracker.model.TransactionType;

import java.io.BufferedWriter;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Core business service handling validation, analytics, Collections,
 * File I/O, Object Serialization, and Logging.
 */
public class FinanceService {
    private static final Logger LOGGER = Logger.getLogger(FinanceService.class.getName());

    public static final List<String> DEFAULT_EXPENSE_CATEGORIES = Arrays.asList(
            "Food & Dining", "Housing & Rent", "Transportation", "Utilities",
            "Entertainment", "Shopping", "Healthcare", "Education", "Other"
    );

    public static final List<String> DEFAULT_INCOME_CATEGORIES = Arrays.asList(
            "Salary", "Freelance", "Allowance", "Investments", "Gift", "Other"
    );

    private final FinanceDao dao;
    private final List<Transaction> cachedTransactions = new ArrayList<>();
    private final Map<String, Budget> cachedBudgets = new HashMap<>();

    public FinanceService(FinanceDao dao) {
        this.dao = dao;
    }

    public void initialize() {
        dao.initSchema();
        reloadFromDatabase();
        if (cachedTransactions.isEmpty() && cachedBudgets.isEmpty()) {
            loadSampleData();
        }
    }

    public void reloadFromDatabase() {
        cachedTransactions.clear();
        cachedTransactions.addAll(dao.findAllTransactions());

        cachedBudgets.clear();
        for (Budget b : dao.findAllBudgets()) {
            cachedBudgets.put(b.getCategory().toLowerCase(), b);
        }
        LOGGER.info("Loaded " + cachedTransactions.size() + " transactions and " + cachedBudgets.size() + " budgets.");
    }

    public void addTransaction(LocalDate date, TransactionType type, String category, String description, double amount)
            throws InvalidTransactionException {
        validateTransaction(date, category, amount);
        Transaction tx = new Transaction(date, type, category, description, amount);
        dao.insertTransaction(tx);
        cachedTransactions.add(tx);
        cachedTransactions.sort(Comparator.comparing(Transaction::getDate).reversed());
        LOGGER.info("Added transaction: " + tx.getSummaryLine());
    }

    public void updateTransaction(Transaction tx) throws InvalidTransactionException {
        validateTransaction(tx.getDate(), tx.getCategory(), tx.getAmount());
        dao.updateTransaction(tx);
        reloadFromDatabase();
        LOGGER.info("Updated transaction id=" + tx.getId());
    }

    public void deleteTransaction(String id) {
        if (dao.deleteTransaction(id)) {
            Iterator<Transaction> it = cachedTransactions.iterator();
            while (it.hasNext()) {
                if (it.next().getId().equals(id)) {
                    it.remove();
                    break;
                }
            }
            LOGGER.info("Deleted transaction id=" + id);
        }
    }

    private void validateTransaction(LocalDate date, String category, double amount) throws InvalidTransactionException {
        if (date == null) {
            throw new InvalidTransactionException("Transaction date cannot be empty.");
        }
        if (category == null || category.isBlank()) {
            throw new InvalidTransactionException("Category cannot be blank.");
        }
        if (Double.isNaN(amount) || amount <= 0) {
            throw new InvalidTransactionException("Amount must be greater than zero.");
        }
    }

    public List<Transaction> getTransactionsForMonth(YearMonth month, String typeFilter, String searchQuery, boolean sortByAmount) {
        String query = searchQuery == null ? "" : searchQuery.trim().toLowerCase();
        List<Transaction> result = new ArrayList<>();

        Iterator<Transaction> it = cachedTransactions.iterator();
        while (it.hasNext()) {
            Transaction t = it.next();
            if (month != null && !YearMonth.from(t.getDate()).equals(month)) {
                continue;
            }
            if (typeFilter != null && !"All".equalsIgnoreCase(typeFilter)
                    && !t.getType().getLabel().equalsIgnoreCase(typeFilter)) {
                continue;
            }
            if (!query.isEmpty()
                    && !t.getCategory().toLowerCase().contains(query)
                    && !t.getDescription().toLowerCase().contains(query)) {
                continue;
            }
            result.add(t);
        }

        if (sortByAmount) {
            result.sort(Comparator.comparingDouble(Transaction::getAmount).reversed());
        } else {
            result.sort(Comparator.comparing(Transaction::getDate).reversed());
        }
        return result;
    }

    public double getMonthlyIncome(YearMonth month) {
        double total = 0.0;
        for (Transaction t : cachedTransactions) {
            if (YearMonth.from(t.getDate()).equals(month) && t.getType() == TransactionType.INCOME) {
                total += t.getAmount();
            }
        }
        return total;
    }

    public double getMonthlyExpense(YearMonth month) {
        double total = 0.0;
        for (Transaction t : cachedTransactions) {
            if (YearMonth.from(t.getDate()).equals(month) && t.getType() == TransactionType.EXPENSE) {
                total += t.getAmount();
            }
        }
        return total;
    }

    public Map<String, Double> getExpenseByCategory(YearMonth month) {
        Map<String, Double> totals = new HashMap<>();
        for (Transaction t : cachedTransactions) {
            if (YearMonth.from(t.getDate()).equals(month) && t.getType() == TransactionType.EXPENSE) {
                totals.merge(t.getCategory(), t.getAmount(), Double::sum);
            }
        }
        List<Map.Entry<String, Double>> entries = new ArrayList<>(totals.entrySet());
        entries.sort(Map.Entry.<String, Double>comparingByValue().reversed());

        Map<String, Double> sorted = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : entries) {
            sorted.put(entry.getKey(), entry.getValue());
        }
        return sorted;
    }

    public Set<String> getKnownCategories(TransactionType type) {
        Set<String> categories = new HashSet<>(
                type == TransactionType.INCOME ? DEFAULT_INCOME_CATEGORIES : DEFAULT_EXPENSE_CATEGORIES
        );
        for (Transaction t : cachedTransactions) {
            if (t.getType() == type) {
                categories.add(t.getCategory());
            }
        }
        return categories;
    }

    public void setBudget(String category, double limit) throws InvalidTransactionException {
        if (category == null || category.isBlank()) {
            throw new InvalidTransactionException("Budget category cannot be blank.");
        }
        if (limit <= 0) {
            throw new InvalidTransactionException("Budget limit must be greater than zero.");
        }
        Budget budget = new Budget(category.trim(), limit);
        dao.saveBudget(budget);
        cachedBudgets.put(budget.getCategory().toLowerCase(), budget);
        LOGGER.info("Saved budget: " + budget.getSummaryLine());
    }

    public void removeBudget(String category) {
        dao.deleteBudget(category);
        cachedBudgets.remove(category.toLowerCase());
        LOGGER.info("Removed budget for category=" + category);
    }

    public Optional<Budget> getBudget(String category) {
        if (category == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(cachedBudgets.get(category.toLowerCase()));
    }

    public List<Budget> getAllBudgets() {
        List<Budget> list = new ArrayList<>(cachedBudgets.values());
        list.sort(Comparator.comparing(Budget::getCategory));
        return list;
    }

    public double getSpentForCategory(String category, YearMonth month) {
        double spent = 0.0;
        for (Transaction t : cachedTransactions) {
            if (t.getType() == TransactionType.EXPENSE
                    && YearMonth.from(t.getDate()).equals(month)
                    && t.getCategory().equalsIgnoreCase(category)) {
                spent += t.getAmount();
            }
        }
        return spent;
    }

    public List<String> getBudgetAlerts(YearMonth month) {
        List<String> alerts = new ArrayList<>();
        for (Budget b : getAllBudgets()) {
            double spent = getSpentForCategory(b.getCategory(), month);
            double limit = b.getMonthlyLimit();
            long pct = Math.round((spent / limit) * 100.0);
            if (spent > limit) {
                alerts.add(String.format("OVER BUDGET: %s spent $%,.2f / $%,.2f (%d%%)", b.getCategory(), spent, limit, pct));
            } else if (pct >= 85) {
                alerts.add(String.format("NEAR LIMIT: %s spent $%,.2f / $%,.2f (%d%%)", b.getCategory(), spent, limit, pct));
            }
        }
        if (alerts.isEmpty()) {
            alerts.add("All tracked budgets are within safe limits for " + month + ".");
        }
        return alerts;
    }

    public String buildMonthlySummaryText(YearMonth month) {
        String currency = AppConfig.get("app.currency", "$");
        double income = getMonthlyIncome(month);
        double expense = getMonthlyExpense(month);
        double net = income - expense;
        double savingsRate = income > 0 ? (net / income) * 100.0 : 0.0;

        StringBuilder sb = new StringBuilder();
        sb.append("====================================================\n");
        sb.append("  MONTHLY SPENDING SUMMARY: ").append(month.format(DateTimeFormatter.ofPattern("MMMM yyyy"))).append("\n");
        sb.append("====================================================\n");
        sb.append(String.format("Total Income   : %s%,.2f%n", currency, income));
        sb.append(String.format("Total Expenses : %s%,.2f%n", currency, expense));
        sb.append(String.format("Net Savings    : %s%,.2f (%.1f%%)%n%n", currency, net, savingsRate));

        sb.append("Category Breakdown:\n");
        sb.append("----------------------------------------------------\n");
        Map<String, Double> byCategory = getExpenseByCategory(month);
        if (byCategory.isEmpty()) {
            sb.append("No expenses recorded for this month.\n");
        } else {
            for (Map.Entry<String, Double> e : byCategory.entrySet()) {
                double pct = expense > 0 ? (e.getValue() / expense) * 100.0 : 0.0;
                Optional<Budget> budgetOpt = getBudget(e.getKey());
                String budgetText = budgetOpt
                        .map(b -> String.format(" | Budget: %s%,.2f", currency, b.getMonthlyLimit()))
                        .orElse("");
                sb.append(String.format("%-18s %s%,9.2f (%5.1f%%)%s%n",
                        e.getKey(), currency, e.getValue(), pct, budgetText));
            }
        }
        sb.append("\nTransactions:\n");
        sb.append("----------------------------------------------------\n");
        List<Transaction> txs = getTransactionsForMonth(month, "All", "", false);
        if (txs.isEmpty()) {
            sb.append("No transactions found.\n");
        } else {
            for (Transaction t : txs) {
                sb.append(t.getSummaryLine()).append("\n");
            }
        }
        return sb.toString();
    }

    /**
     * Exports a formatted monthly summary report using Java Character Streams (BufferedWriter/FileWriter).
     */
    public void exportMonthlyReport(YearMonth month, Path outputPath) throws IOException {
        if (outputPath.getParent() != null) {
            Files.createDirectories(outputPath.getParent());
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputPath.toFile()))) {
            writer.write(buildMonthlySummaryText(month));
        }
        LOGGER.info("Exported monthly summary to " + outputPath);
    }

    /**
     * Saves a binary backup snapshot using ObjectOutputStream (Serialization).
     */
    public void saveSerializedBackup(Path backupPath) throws IOException {
        if (backupPath.getParent() != null) {
            Files.createDirectories(backupPath.getParent());
        }
        FinanceBackupSnapshot snapshot = new FinanceBackupSnapshot(
                new ArrayList<>(cachedTransactions),
                new ArrayList<>(cachedBudgets.values())
        );
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(backupPath.toFile()))) {
            oos.writeObject(snapshot);
        }
        LOGGER.info("Saved serialized backup to " + backupPath);
    }

    /**
     * Restores transactions and budgets from a binary backup using ObjectInputStream (Deserialization).
     */
    public void restoreSerializedBackup(Path backupPath) throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(backupPath.toFile()))) {
            FinanceBackupSnapshot snapshot = (FinanceBackupSnapshot) ois.readObject();
            dao.replaceAllWithSeedData(snapshot.transactions, snapshot.budgets);
            reloadFromDatabase();
        }
        LOGGER.info("Restored serialized backup from " + backupPath);
    }

    public void loadSampleData() {
        List<Transaction> sampleTx = new ArrayList<>();
        List<Budget> sampleBudgets = new ArrayList<>();

        YearMonth now = YearMonth.now();
        for (int m = 3; m >= 0; m--) {
            YearMonth ym = now.minusMonths(m);
            sampleTx.add(new Transaction(ym.atDay(1), TransactionType.INCOME, "Salary", "Monthly stipend / salary", 2500.00));
            if (m % 2 == 0) {
                sampleTx.add(new Transaction(ym.atDay(12), TransactionType.INCOME, "Freelance", "Java project work", 420.00));
            }
            sampleTx.add(new Transaction(ym.atDay(2), TransactionType.EXPENSE, "Housing & Rent", "Apartment rent", 850.00));
            sampleTx.add(new Transaction(ym.atDay(5), TransactionType.EXPENSE, "Food & Dining", "Weekly groceries", 165.00 + m * 10));
            sampleTx.add(new Transaction(ym.atDay(9), TransactionType.EXPENSE, "Transportation", "Monthly transit pass", 65.00));
            sampleTx.add(new Transaction(ym.atDay(15), TransactionType.EXPENSE, "Utilities", "Electricity & Wi-Fi", 98.00));
            sampleTx.add(new Transaction(ym.atDay(20), TransactionType.EXPENSE, "Entertainment", "Movies & outings", 60.00 + m * 8));
            sampleTx.add(new Transaction(ym.atDay(24), TransactionType.EXPENSE, "Food & Dining", "Dining out", 110.00));
        }

        sampleBudgets.add(new Budget("Food & Dining", 320.00));
        sampleBudgets.add(new Budget("Housing & Rent", 900.00));
        sampleBudgets.add(new Budget("Transportation", 100.00));
        sampleBudgets.add(new Budget("Utilities", 120.00));
        sampleBudgets.add(new Budget("Entertainment", 90.00));

        try {
            dao.replaceAllWithSeedData(sampleTx, sampleBudgets);
            reloadFromDatabase();
        } catch (FinanceStorageException e) {
            throw e;
        }
    }

    private static class FinanceBackupSnapshot implements Serializable {
        private static final long serialVersionUID = 1L;
        final List<Transaction> transactions;
        final List<Budget> budgets;

        FinanceBackupSnapshot(List<Transaction> transactions, List<Budget> budgets) {
            this.transactions = transactions;
            this.budgets = budgets;
        }
    }
}
