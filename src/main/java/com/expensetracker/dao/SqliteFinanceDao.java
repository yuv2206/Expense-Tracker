package com.expensetracker.dao;

import com.expensetracker.exception.FinanceStorageException;
import com.expensetracker.model.Budget;
import com.expensetracker.model.Transaction;
import com.expensetracker.model.TransactionType;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * JDBC implementation of FinanceDao using an embedded SQLite database.
 * Demonstrates PreparedStatement, ResultSet, CRUD SQL, and transaction management.
 */
public class SqliteFinanceDao implements FinanceDao {
    private static final Logger LOGGER = Logger.getLogger(SqliteFinanceDao.class.getName());
    private final String jdbcUrl;

    public SqliteFinanceDao(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    @Override
    public void initSchema() {
        try {
            Path dataDir = Paths.get("data");
            if (!Files.exists(dataDir)) {
                Files.createDirectories(dataDir);
            }
            try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
                stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS transactions (" +
                    "id TEXT PRIMARY KEY, " +
                    "tx_date TEXT NOT NULL, " +
                    "tx_type TEXT NOT NULL, " +
                    "category TEXT NOT NULL, " +
                    "description TEXT, " +
                    "amount REAL NOT NULL)"
                );
                stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS budgets (" +
                    "category TEXT PRIMARY KEY, " +
                    "monthly_limit REAL NOT NULL)"
                );
                LOGGER.info("SQLite schema initialized at " + jdbcUrl);
            }
        } catch (Exception e) {
            throw new FinanceStorageException("Failed to initialize SQLite database schema", e);
        }
    }

    @Override
    public void insertTransaction(Transaction t) {
        String sql = "INSERT INTO transactions (id, tx_date, tx_type, category, description, amount) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.getId());
            ps.setString(2, t.getDate().toString());
            ps.setString(3, t.getType().name());
            ps.setString(4, t.getCategory());
            ps.setString(5, t.getDescription());
            ps.setDouble(6, t.getAmount());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new FinanceStorageException("Failed to insert transaction " + t.getId(), e);
        }
    }

    @Override
    public void updateTransaction(Transaction t) {
        String sql = "UPDATE transactions SET tx_date = ?, tx_type = ?, category = ?, description = ?, amount = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.getDate().toString());
            ps.setString(2, t.getType().name());
            ps.setString(3, t.getCategory());
            ps.setString(4, t.getDescription());
            ps.setDouble(5, t.getAmount());
            ps.setString(6, t.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new FinanceStorageException("Failed to update transaction " + t.getId(), e);
        }
    }

    @Override
    public boolean deleteTransaction(String id) {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new FinanceStorageException("Failed to delete transaction " + id, e);
        }
    }

    @Override
    public List<Transaction> findAllTransactions() {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT id, tx_date, tx_type, category, description, amount FROM transactions ORDER BY tx_date DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Transaction(
                    rs.getString("id"),
                    LocalDate.parse(rs.getString("tx_date")),
                    TransactionType.valueOf(rs.getString("tx_type")),
                    rs.getString("category"),
                    rs.getString("description"),
                    rs.getDouble("amount")
                ));
            }
        } catch (SQLException e) {
            throw new FinanceStorageException("Failed to load transactions from database", e);
        }
        return list;
    }

    @Override
    public void saveBudget(Budget budget) {
        String sql = "INSERT INTO budgets (category, monthly_limit) VALUES (?, ?) " +
                     "ON CONFLICT(category) DO UPDATE SET monthly_limit = excluded.monthly_limit";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, budget.getCategory());
            ps.setDouble(2, budget.getMonthlyLimit());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new FinanceStorageException("Failed to save budget for " + budget.getCategory(), e);
        }
    }

    @Override
    public void deleteBudget(String category) {
        String sql = "DELETE FROM budgets WHERE category = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new FinanceStorageException("Failed to delete budget for " + category, e);
        }
    }

    @Override
    public Optional<Budget> findBudgetByCategory(String category) {
        String sql = "SELECT category, monthly_limit FROM budgets WHERE category = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Budget(rs.getString("category"), rs.getDouble("monthly_limit")));
                }
            }
        } catch (SQLException e) {
            throw new FinanceStorageException("Failed to look up budget for " + category, e);
        }
        return Optional.empty();
    }

    @Override
    public List<Budget> findAllBudgets() {
        List<Budget> list = new ArrayList<>();
        String sql = "SELECT category, monthly_limit FROM budgets ORDER BY category ASC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Budget(rs.getString("category"), rs.getDouble("monthly_limit")));
            }
        } catch (SQLException e) {
            throw new FinanceStorageException("Failed to load budgets from database", e);
        }
        return list;
    }

    @Override
    public void replaceAllWithSeedData(List<Transaction> transactions, List<Budget> budgets) {
        // Demonstrates JDBC Transaction Management (setAutoCommit, commit, rollback)
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (Statement clearStmt = conn.createStatement();
                 PreparedStatement txPs = conn.prepareStatement(
                     "INSERT INTO transactions (id, tx_date, tx_type, category, description, amount) VALUES (?, ?, ?, ?, ?, ?)");
                 PreparedStatement bPs = conn.prepareStatement(
                     "INSERT INTO budgets (category, monthly_limit) VALUES (?, ?)")) {

                clearStmt.executeUpdate("DELETE FROM transactions");
                clearStmt.executeUpdate("DELETE FROM budgets");

                for (Transaction t : transactions) {
                    txPs.setString(1, t.getId());
                    txPs.setString(2, t.getDate().toString());
                    txPs.setString(3, t.getType().name());
                    txPs.setString(4, t.getCategory());
                    txPs.setString(5, t.getDescription());
                    txPs.setDouble(6, t.getAmount());
                    txPs.addBatch();
                }
                txPs.executeBatch();

                for (Budget b : budgets) {
                    bPs.setString(1, b.getCategory());
                    bPs.setDouble(2, b.getMonthlyLimit());
                    bPs.addBatch();
                }
                bPs.executeBatch();

                conn.commit();
                LOGGER.info("Seeded sample data inside JDBC transaction.");
            } catch (SQLException inner) {
                conn.rollback();
                throw inner;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new FinanceStorageException("Failed to seed database transactionally", e);
        }
    }
}
