package com.expensetracker.ui;

import com.expensetracker.dao.SqliteFinanceDao;
import com.expensetracker.exception.InvalidTransactionException;
import com.expensetracker.model.Budget;
import com.expensetracker.model.Transaction;
import com.expensetracker.model.TransactionType;
import com.expensetracker.service.AppConfig;
import com.expensetracker.service.FinanceService;
import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Main JavaFX Application demonstrating lifecycle (init, start, stop),
 * Layouts (BorderPane, HBox, VBox, GridPane, StackPane), Controls, Charts, and Event Handling.
 */
public class ExpenseTrackerApp extends Application {
    private static final Logger LOGGER = Logger.getLogger(ExpenseTrackerApp.class.getName());
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy");

    private FinanceService service;
    private YearMonth selectedMonth = YearMonth.now();
    private String currency = "$";

    // Dashboard controls
    private Label monthLabel;
    private Label incomeValueLabel;
    private Label expenseValueLabel;
    private Label savingsValueLabel;
    private PieChart expensePieChart;
    private BarChart<String, Number> monthlyBarChart;
    private ListView<String> alertsListView;

    // Transactions tab controls
    private TableView<Transaction> transactionTable;
    private final ObservableList<Transaction> tableData = FXCollections.observableArrayList();
    private ComboBox<String> filterTypeCombo;
    private TextField searchField;
    private CheckBox allMonthsCheckBox;
    private CheckBox sortByAmountCheckBox;

    // Budgets tab controls
    private VBox budgetCardsBox;

    // Summary tab controls
    private TextArea summaryTextArea;

    @Override
    public void init() {
        AppConfig.initLogging();
        currency = AppConfig.get("app.currency", "$");
        String dbUrl = AppConfig.get("db.url", "jdbc:sqlite:data/expense_tracker.db");
        service = new FinanceService(new SqliteFinanceDao(dbUrl));
        service.initialize();
        LOGGER.info("JavaFX Application init() completed.");
    }

    @Override
    public void start(Stage primaryStage) {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f4f6f9; -fx-font-family: 'Segoe UI', Arial, sans-serif;");
        root.setTop(buildHeaderBar(primaryStage));

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.getTabs().addAll(
                new Tab("Dashboard & Charts", buildDashboardTab()),
                new Tab("Transactions", buildTransactionsTab()),
                new Tab("Budgets", buildBudgetsTab()),
                new Tab("Monthly Summary & Export", buildSummaryTab(primaryStage))
        );
        root.setCenter(tabPane);

        Scene scene = new Scene(root, 1100, 740);
        primaryStage.setTitle(AppConfig.get("app.title", "Expense Tracker & Analytics"));
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(620);
        primaryStage.setScene(scene);
        primaryStage.show();

        refreshAll();
        LOGGER.info("JavaFX Application start() displayed primary stage.");
    }

    @Override
    public void stop() {
        LOGGER.info("JavaFX Application stop() called. Shutting down cleanly.");
    }

    private HBox buildHeaderBar(Stage stage) {
        HBox header = new HBox(12);
        header.setPadding(new Insets(12, 18, 12, 18));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: #1e293b;");

        Label title = new Label(AppConfig.get("app.title", "Expense Tracker & Analytics"));
        title.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button prevBtn = new Button("<");
        prevBtn.setOnAction(e -> {
            selectedMonth = selectedMonth.minusMonths(1);
            refreshAll();
        });

        monthLabel = new Label();
        monthLabel.setStyle("-fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold;");

        Button nextBtn = new Button(">");
        nextBtn.setOnAction(e -> {
            selectedMonth = selectedMonth.plusMonths(1);
            refreshAll();
        });

        Button resetSampleBtn = new Button("Reset Sample Data");
        resetSampleBtn.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Replace current database records with sample transactions & budgets?",
                    ButtonType.YES, ButtonType.NO);
            confirm.initOwner(stage);
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.YES) {
                    service.loadSampleData();
                    selectedMonth = YearMonth.now();
                    refreshAll();
                }
            });
        });

        header.getChildren().addAll(title, spacer, prevBtn, monthLabel, nextBtn, resetSampleBtn);
        return header;
    }

    private VBox buildDashboardTab() {
        VBox container = new VBox(14);
        container.setPadding(new Insets(14));

        // KPI cards in GridPane + StackPane
        GridPane kpiGrid = new GridPane();
        kpiGrid.setHgap(12);

        incomeValueLabel = new Label();
        expenseValueLabel = new Label();
        savingsValueLabel = new Label();

        StackPane incomeCard = createKpiCard("Total Income", incomeValueLabel, "#16a34a");
        StackPane expenseCard = createKpiCard("Total Expenses", expenseValueLabel, "#dc2626");
        StackPane savingsCard = createKpiCard("Net Savings", savingsValueLabel, "#2563eb");

        GridPane.setHgrow(incomeCard, Priority.ALWAYS);
        GridPane.setHgrow(expenseCard, Priority.ALWAYS);
        GridPane.setHgrow(savingsCard, Priority.ALWAYS);
        incomeCard.setMaxWidth(Double.MAX_VALUE);
        expenseCard.setMaxWidth(Double.MAX_VALUE);
        savingsCard.setMaxWidth(Double.MAX_VALUE);

        kpiGrid.addRow(0, incomeCard, expenseCard, savingsCard);

        // Charts Row (PieChart + BarChart)
        HBox chartsRow = new HBox(12);
        VBox.setVgrow(chartsRow, Priority.ALWAYS);

        expensePieChart = new PieChart();
        expensePieChart.setTitle("Expenses by Category");
        expensePieChart.setLabelsVisible(true);
        expensePieChart.setLegendVisible(true);
        VBox pieBox = wrapCard(expensePieChart);
        HBox.setHgrow(pieBox, Priority.ALWAYS);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        xAxis.setLabel("Month");
        yAxis.setLabel("Amount (" + currency + ")");
        monthlyBarChart = new BarChart<>(xAxis, yAxis);
        monthlyBarChart.setTitle("6-Month Income vs. Expenses");
        monthlyBarChart.setAnimated(false);
        VBox barBox = wrapCard(monthlyBarChart);
        HBox.setHgrow(barBox, Priority.ALWAYS);

        chartsRow.getChildren().addAll(pieBox, barBox);

        // Budget Alerts ListView
        alertsListView = new ListView<>();
        alertsListView.setPrefHeight(95);
        VBox alertCard = wrapCard(new Label("Budget Status & Alerts"), alertsListView);

        container.getChildren().addAll(kpiGrid, chartsRow, alertCard);
        return container;
    }

    private StackPane createKpiCard(String title, Label valueLabel, String colorHex) {
        VBox content = new VBox(6);
        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");
        valueLabel.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 22px; -fx-font-weight: bold;");
        content.getChildren().addAll(titleLbl, valueLabel);

        StackPane card = new StackPane(content);
        card.setPadding(new Insets(12, 16, 12, 16));
        card.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 6; -fx-background-radius: 6;");
        return card;
    }

    private VBox wrapCard(javafx.scene.Node... nodes) {
        VBox box = new VBox(8, nodes);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 6; -fx-background-radius: 6;");
        return box;
    }

    @SuppressWarnings("unchecked")
    private VBox buildTransactionsTab() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(14));

        // Input form using GridPane
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);

        ComboBox<TransactionType> typeBox = new ComboBox<>(FXCollections.observableArrayList(TransactionType.values()));
        typeBox.setValue(TransactionType.EXPENSE);

        ComboBox<String> categoryBox = new ComboBox<>();
        categoryBox.setEditable(true);
        categoryBox.getItems().addAll(service.getKnownCategories(TransactionType.EXPENSE));
        categoryBox.setValue("Food & Dining");

        typeBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            categoryBox.getItems().setAll(service.getKnownCategories(newVal));
            if (!categoryBox.getItems().isEmpty()) {
                categoryBox.setValue(categoryBox.getItems().get(0));
            }
        });

        DatePicker datePicker = new DatePicker(LocalDate.now());
        TextField amountField = new TextField();
        amountField.setPromptText("e.g. 45.50");
        TextField descField = new TextField();
        descField.setPromptText("Description / Note");

        Button addBtn = new Button("Add Transaction");
        addBtn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold;");
        addBtn.setOnAction(e -> {
            try {
                LocalDate date = datePicker.getValue();
                TransactionType type = typeBox.getValue();
                String category = categoryBox.getEditor().getText().trim();
                if (category.isEmpty() && categoryBox.getValue() != null) {
                    category = categoryBox.getValue();
                }
                double amount = Double.parseDouble(amountField.getText().trim());
                service.addTransaction(date, type, category, descField.getText(), amount);
                amountField.clear();
                descField.clear();
                refreshAll();
            } catch (NumberFormatException ex) {
                showError("Invalid Amount", "Please enter a valid numeric amount (e.g. 25.00).");
            } catch (InvalidTransactionException ex) {
                showError("Validation Error", ex.getMessage());
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "Error adding transaction", ex);
                showError("Error", "Could not save transaction: " + ex.getMessage());
            }
        });

        form.addRow(0, new Label("Type:"), typeBox, new Label("Category:"), categoryBox, new Label("Date:"), datePicker);
        form.addRow(1, new Label("Amount (" + currency + "):"), amountField, new Label("Description:"), descField, addBtn);
        VBox formCard = wrapCard(form);

        // Filter bar
        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterTypeCombo = new ComboBox<>(FXCollections.observableArrayList("All", "Income", "Expense"));
        filterTypeCombo.setValue("All");
        filterTypeCombo.setOnAction(e -> refreshTransactionsTable());

        searchField = new TextField();
        searchField.setPromptText("Search category or note...");
        searchField.textProperty().addListener((obs, o, n) -> refreshTransactionsTable());

        allMonthsCheckBox = new CheckBox("All Months");
        allMonthsCheckBox.setOnAction(e -> refreshTransactionsTable());

        sortByAmountCheckBox = new CheckBox("Sort by Highest Amount");
        sortByAmountCheckBox.setOnAction(e -> refreshTransactionsTable());

        Button editBtn = new Button("Edit Selected");
        editBtn.setOnAction(e -> handleEditSelected());

        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.setStyle("-fx-text-fill: #dc2626;");
        deleteBtn.setOnAction(e -> {
            Transaction selected = transactionTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showError("No Selection", "Please select a transaction row to delete.");
                return;
            }
            service.deleteTransaction(selected.getId());
            refreshAll();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        filterBar.getChildren().addAll(
                new Label("Type:"), filterTypeCombo,
                new Label("Search:"), searchField,
                allMonthsCheckBox, sortByAmountCheckBox,
                spacer, editBtn, deleteBtn
        );

        // TableView
        transactionTable = new TableView<>(tableData);
        transactionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(transactionTable, Priority.ALWAYS);

        TableColumn<Transaction, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDate().toString()));

        TableColumn<Transaction, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType().getLabel()));

        TableColumn<Transaction, String> catCol = new TableColumn<>("Category");
        catCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));

        TableColumn<Transaction, String> descCol = new TableColumn<>("Description");
        descCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));

        TableColumn<Transaction, String> amtCol = new TableColumn<>("Amount");
        amtCol.setCellValueFactory(c -> {
            Transaction t = c.getValue();
            String sign = t.getType() == TransactionType.INCOME ? "+ " : "- ";
            return new SimpleStringProperty(sign + currency + String.format("%,.2f", t.getAmount()));
        });

        transactionTable.getColumns().addAll(List.of(dateCol, typeCol, catCol, descCol, amtCol));

        VBox tableCard = wrapCard(filterBar, transactionTable);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        root.getChildren().addAll(formCard, tableCard);
        return root;
    }

    private VBox buildBudgetsTab() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(14));

        HBox form = new HBox(10);
        form.setAlignment(Pos.CENTER_LEFT);
        ComboBox<String> catBox = new ComboBox<>();
        catBox.setEditable(true);
        catBox.getItems().addAll(service.getKnownCategories(TransactionType.EXPENSE));
        catBox.setValue("Food & Dining");

        TextField limitField = new TextField();
        limitField.setPromptText("Monthly limit");

        Button saveBtn = new Button("Set / Update Budget");
        saveBtn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold;");
        saveBtn.setOnAction(e -> {
            try {
                String cat = catBox.getEditor().getText().trim();
                if (cat.isEmpty() && catBox.getValue() != null) {
                    cat = catBox.getValue();
                }
                double limit = Double.parseDouble(limitField.getText().trim());
                service.setBudget(cat, limit);
                limitField.clear();
                refreshAll();
            } catch (NumberFormatException ex) {
                showError("Invalid Limit", "Please enter a valid numeric budget limit.");
            } catch (InvalidTransactionException ex) {
                showError("Validation Error", ex.getMessage());
            }
        });

        form.getChildren().addAll(new Label("Expense Category:"), catBox,
                new Label("Limit (" + currency + "):"), limitField, saveBtn);

        budgetCardsBox = new VBox(10);
        ScrollPane scroll = new ScrollPane(budgetCardsBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.getChildren().addAll(wrapCard(form), scroll);
        return root;
    }

    private VBox buildSummaryTab(Stage stage) {
        VBox root = new VBox(12);
        root.setPadding(new Insets(14));

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_LEFT);

        Button exportTxtBtn = new Button("Export Monthly Report (.txt)");
        exportTxtBtn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold;");
        exportTxtBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setInitialFileName("summary-" + selectedMonth + ".txt");
            File file = chooser.showSaveDialog(stage);
            if (file != null) {
                try {
                    service.exportMonthlyReport(selectedMonth, file.toPath());
                    showInfo("Export Complete", "Saved monthly report to:\n" + file.getAbsolutePath());
                } catch (Exception ex) {
                    showError("Export Error", ex.getMessage());
                }
            }
        });

        Button backupBtn = new Button("Save Serialized Backup (.ser)");
        backupBtn.setOnAction(e -> {
            try {
                Path backupPath = Paths.get(AppConfig.get("backup.file", "data/finance_backup.ser"));
                service.saveSerializedBackup(backupPath);
                showInfo("Backup Saved", "Serialized backup saved to:\n" + backupPath.toAbsolutePath());
            } catch (Exception ex) {
                showError("Backup Error", ex.getMessage());
            }
        });

        Button restoreBtn = new Button("Restore Backup (.ser)");
        restoreBtn.setOnAction(e -> {
            try {
                Path backupPath = Paths.get(AppConfig.get("backup.file", "data/finance_backup.ser"));
                service.restoreSerializedBackup(backupPath);
                refreshAll();
                showInfo("Restore Complete", "Restored transactions & budgets from:\n" + backupPath.toAbsolutePath());
            } catch (Exception ex) {
                showError("Restore Error", "Could not restore backup: " + ex.getMessage());
            }
        });

        actions.getChildren().addAll(exportTxtBtn, backupBtn, restoreBtn);

        summaryTextArea = new TextArea();
        summaryTextArea.setEditable(false);
        summaryTextArea.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace; -fx-font-size: 13px;");
        VBox.setVgrow(summaryTextArea, Priority.ALWAYS);

        root.getChildren().addAll(wrapCard(actions), summaryTextArea);
        return root;
    }

    private void refreshAll() {
        monthLabel.setText(selectedMonth.format(MONTH_FMT));

        double income = service.getMonthlyIncome(selectedMonth);
        double expense = service.getMonthlyExpense(selectedMonth);
        double net = income - expense;

        incomeValueLabel.setText(String.format("%s%,.2f", currency, income));
        expenseValueLabel.setText(String.format("%s%,.2f", currency, expense));
        savingsValueLabel.setText(String.format("%s%s%,.2f", net < 0 ? "-" : "", currency, Math.abs(net)));
        savingsValueLabel.setStyle("-fx-text-fill: " + (net >= 0 ? "#16a34a" : "#dc2626")
                + "; -fx-font-size: 22px; -fx-font-weight: bold;");

        refreshCharts();
        alertsListView.setItems(FXCollections.observableArrayList(service.getBudgetAlerts(selectedMonth)));
        refreshTransactionsTable();
        refreshBudgets();
        summaryTextArea.setText(service.buildMonthlySummaryText(selectedMonth));
    }

    private void refreshCharts() {
        // PieChart
        ObservableList<PieChart.Data> pieItems = FXCollections.observableArrayList();
        Map<String, Double> byCategory = service.getExpenseByCategory(selectedMonth);
        for (Map.Entry<String, Double> entry : byCategory.entrySet()) {
            pieItems.add(new PieChart.Data(
                    String.format("%s (%s%,.0f)", entry.getKey(), currency, entry.getValue()),
                    entry.getValue()
            ));
        }
        expensePieChart.setData(pieItems);

        // BarChart (last 6 months)
        XYChart.Series<String, Number> incomeSeries = new XYChart.Series<>();
        incomeSeries.setName("Income");
        XYChart.Series<String, Number> expenseSeries = new XYChart.Series<>();
        expenseSeries.setName("Expense");

        DateTimeFormatter shortFmt = DateTimeFormatter.ofPattern("MMM yy");
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = selectedMonth.minusMonths(i);
            String label = ym.format(shortFmt);
            incomeSeries.getData().add(new XYChart.Data<>(label, service.getMonthlyIncome(ym)));
            expenseSeries.getData().add(new XYChart.Data<>(label, service.getMonthlyExpense(ym)));
        }
        monthlyBarChart.getData().setAll(List.of(incomeSeries, expenseSeries));
    }

    private void refreshTransactionsTable() {
        YearMonth monthFilter = allMonthsCheckBox.isSelected() ? null : selectedMonth;
        List<Transaction> list = service.getTransactionsForMonth(
                monthFilter,
                filterTypeCombo.getValue(),
                searchField.getText(),
                sortByAmountCheckBox.isSelected()
        );
        tableData.setAll(list);
    }

    private void refreshBudgets() {
        budgetCardsBox.getChildren().clear();
        List<Budget> budgets = service.getAllBudgets();
        if (budgets.isEmpty()) {
            budgetCardsBox.getChildren().add(wrapCard(new Label("No budgets set yet. Add one above!")));
            return;
        }
        for (Budget b : budgets) {
            double spent = service.getSpentForCategory(b.getCategory(), selectedMonth);
            double limit = b.getMonthlyLimit();
            double ratio = limit > 0 ? spent / limit : 0.0;
            long pct = Math.round(ratio * 100.0);

            Label header = new Label(String.format("%s — %s%,.2f spent of %s%,.2f (%d%%)",
                    b.getCategory(), currency, spent, currency, limit, pct));
            header.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

            ProgressBar bar = new ProgressBar(Math.min(1.0, ratio));
            bar.setMaxWidth(Double.MAX_VALUE);
            String barColor = ratio > 1.0 ? "#dc2626" : (ratio >= 0.85 ? "#d97706" : "#16a34a");
            bar.setStyle("-fx-accent: " + barColor + ";");
            HBox.setHgrow(bar, Priority.ALWAYS);

            Button removeBtn = new Button("Remove");
            removeBtn.setOnAction(e -> {
                service.removeBudget(b.getCategory());
                refreshAll();
            });

            HBox barRow = new HBox(10, bar, removeBtn);
            barRow.setAlignment(Pos.CENTER_LEFT);
            budgetCardsBox.getChildren().add(wrapCard(header, barRow));
        }
    }

    private void handleEditSelected() {
        Transaction selected = transactionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("No Selection", "Please select a transaction row to edit.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Transaction");
        ButtonType saveType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));

        ComboBox<TransactionType> editType = new ComboBox<>(FXCollections.observableArrayList(TransactionType.values()));
        editType.setValue(selected.getType());
        TextField editCategory = new TextField(selected.getCategory());
        DatePicker editDate = new DatePicker(selected.getDate());
        TextField editAmount = new TextField(String.format("%.2f", selected.getAmount()));
        TextField editDesc = new TextField(selected.getDescription());

        grid.addRow(0, new Label("Type:"), editType);
        grid.addRow(1, new Label("Category:"), editCategory);
        grid.addRow(2, new Label("Date:"), editDate);
        grid.addRow(3, new Label("Amount:"), editAmount);
        grid.addRow(4, new Label("Description:"), editDesc);
        dialog.getDialogPane().setContent(grid);

        dialog.showAndWait().ifPresent(btn -> {
            if (btn == saveType) {
                try {
                    LocalDate newDate = editDate.getValue();
                    if (newDate == null) {
                        throw new InvalidTransactionException("Transaction date cannot be empty.");
                    }
                    double newAmount = Double.parseDouble(editAmount.getText().trim());
                    Transaction updated = new Transaction(
                            selected.getId(),
                            newDate,
                            editType.getValue(),
                            editCategory.getText(),
                            editDesc.getText(),
                            newAmount
                    );
                    service.updateTransaction(updated);
                    refreshAll();
                } catch (NumberFormatException ex) {
                    showError("Invalid Amount", "Please enter a valid numeric amount.");
                } catch (InvalidTransactionException ex) {
                    showError("Validation Error", ex.getMessage());
                }
            }
        });
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
