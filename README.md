# Expense Tracker with Analytics (JavaFX + SQLite + Maven)

A clean, syllabus-aligned Java desktop application to record income and expenses, categorize transactions, generate monthly spending summaries, track category budgets, and visualize expenses using interactive charts.

---

## Syllabus Coverage Matrix

| Syllabus Unit | Concepts Covered | Where Implemented in This Project |
|---|---|---|
| **Unit 1: Java Foundations & OOP** | Packages, Maven (`pom.xml`), `abstract class`, `interface`, inheritance, encapsulation, `static` vs instance members | `pom.xml`, `Summarizable.java` (interface), `AbstractRecord.java` (abstract class), `Transaction.java`, `Budget.java`, `TransactionType.java` |
| **Unit 2: Exceptions, Collections & Generics** | Custom exceptions, `ArrayList`, `HashSet`, `HashMap`, `Iterator`, `Comparator`, Generics, `Optional`, `Math`, `LocalDate` / `YearMonth` | `InvalidTransactionException.java`, `FinanceStorageException.java`, `FinanceService.java` |
| **Unit 3: File I/O, Persistence & Logging** | Character streams (`BufferedWriter`, `FileWriter`), Object Serialization (`ObjectOutputStream`, `ObjectInputStream`), `java.util.logging.Logger`, `.properties` config | `app.properties`, `AppConfig.java`, `FinanceService.java` (`exportMonthlyReport`, `saveSerializedBackup`, `restoreSerializedBackup`) |
| **Unit 4: JDBC & Database Connectivity** | SQLite JDBC, `PreparedStatement`, `ResultSet`, `INSERT`/`UPDATE`/`DELETE`/`SELECT`, Transaction Management (`setAutoCommit`, `commit`, `rollback`), DAO pattern | `FinanceDao.java` (interface), `SqliteFinanceDao.java` |
| **Unit 5: JavaFX UI & Charts** | `Application` lifecycle (`init()`, `start()`, `stop()`), `Stage`, `Scene`, `BorderPane`, `HBox`, `VBox`, `GridPane`, `StackPane`, `TableView`, `ListView`, `TextArea`, `ComboBox`, `CheckBox`, `DatePicker`, `ProgressBar`, `PieChart`, `BarChart`, `Alert`, `FileChooser` | `ExpenseTrackerApp.java`, `Main.java` |

---

## Project Structure

```text
Java Project/
├── pom.xml
├── mvnw.cmd
├── LaunchApp.bat
├── README.md
└── src/main/
    ├── resources/
    │   └── app.properties
    └── java/com/expensetracker/
        ├── Main.java
        ├── exception/
        │   ├── FinanceStorageException.java
        │   └── InvalidTransactionException.java
        ├── model/
        │   ├── AbstractRecord.java
        │   ├── Budget.java
        │   ├── Summarizable.java
        │   ├── Transaction.java
        │   └── TransactionType.java
        ├── dao/
        │   ├── FinanceDao.java
        │   └── SqliteFinanceDao.java
        ├── service/
        │   ├── AppConfig.java
        │   └── FinanceService.java
        └── ui/
            └── ExpenseTrackerApp.java
```

---

## How to Run

### Prerequisites
- **Java JDK 17+**

### Option 1: One-Click Launcher (Windows Explorer)
Double-click `LaunchApp.bat` in the project folder (or create a Desktop shortcut to it).

### Option 2: Using the included Maven Wrapper (No Maven install needed)
```bat
.\mvnw.cmd javafx:run
```
*(Automatically downloads Apache Maven 3.9.9 into `%USERPROFILE%\.m2\wrapper` on first run if `mvn` is not on your PATH.)*

### Option 3: Using VS Code / IntelliJ IDEA / Eclipse
1. Open this folder as a **Maven Project** so your IDE downloads `javafx-controls` and `sqlite-jdbc`.
2. In VS Code's **Maven** sidebar (`JAVA PROJECTS` / `MAVEN`), expand `expense-tracker-fx` → `Plugins` → `javafx` → run `javafx:run`, **or** open `src/main/java/com/expensetracker/Main.java` and click **Run**.

### Option 4: If Maven is already installed globally
```bash
mvn javafx:run
```

---

## Key Features
1. **Dashboard & Charts**: Monthly Income, Expenses, and Net Savings KPI cards; JavaFX **PieChart** for category spending; **BarChart** comparing 6 months of Income vs. Expenses; and a **ListView** of live budget alerts.
2. **Transactions**: Add and delete transactions with input validation (`Alert` dialogs), search by keyword, filter by month/type, and sort by amount.
3. **Budgets**: Set or remove monthly category limits with color-coded `ProgressBar` indicators.
4. **Monthly Summary & Export**: View formatted monthly summaries, export `.txt` reports using character streams, and save/restore `.ser` backups using Java Object Serialization.
