package com.example.trucksmanagment.database;
import com.example.trucksmanagment.models.expense;
import com.example.trucksmanagment.models.Trip;
import java.sql.*;
import com.example.trucksmanagment.models.TripReport;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.time.LocalDateTime;
import java.time.LocalDate;

public class TripDao {
    public void addFullTrip(Trip trip) throws SQLException {
        String tripSql = "INSERT INTO trips(truck_vin, origin, destination, income_usd) VALUES(?,?,?,?)";
        String expenseSql = "INSERT INTO expenses(trip_id, description, local_amount, currency, rate_to_usd, date_added) VALUES(?,?,?,?,?,?)";

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false); // Start Transaction

            // 1. Save the Trip
            try (PreparedStatement pstmtTrip = conn.prepareStatement(tripSql, Statement.RETURN_GENERATED_KEYS)) {
                pstmtTrip.setString(1, trip.getTruckVin());
                pstmtTrip.setString(2, trip.getOrigin());
                pstmtTrip.setString(3, trip.getDestination());
                pstmtTrip.setDouble(4, trip.getIncomeUsd());
                pstmtTrip.executeUpdate();

                // Get the generated trip_id for the expenses
                ResultSet rs = pstmtTrip.getGeneratedKeys();
                if (rs.next()) {
                    int tripId = rs.getInt(1);

                    // 2. Save all Expenses for this trip
                    try (PreparedStatement pstmtExp = conn.prepareStatement(expenseSql)) {
                        for (expense exp : trip.getExpenses()) {
                            pstmtExp.setInt(1, tripId);
                            pstmtExp.setString(2, exp.getDescription());
                            pstmtExp.setDouble(3, exp.getLocalAmount());
                            pstmtExp.setString(4, exp.getCurrency());
                            pstmtExp.setDouble(5, exp.getRateToUsd());
                            pstmtExp.setString(6, exp.getDateAdded().toString());
                            pstmtExp.executeUpdate();
                        }
                    }
                }
                conn.commit(); // Success! Save everything
                System.out.println("Trip and expenses saved successfully.");
            }
        }
    }

    public Trip loadTripWithExpenses(int tripId) {
        String tripSql = "SELECT trip_id, truck_vin, origin, destination, income_usd FROM trips WHERE trip_id = ?";
        String expenseSql = "SELECT expense_id, description, local_amount, currency, rate_to_usd, date_added FROM expenses WHERE trip_id = ? ORDER BY expense_id";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement tripStmt = conn.prepareStatement(tripSql)) {
            tripStmt.setInt(1, tripId);
            try (ResultSet tripRs = tripStmt.executeQuery()) {
                if (!tripRs.next()) {
                    return null;
                }

                Trip trip = new Trip(
                        tripRs.getInt("trip_id"),
                        tripRs.getString("truck_vin"),
                        tripRs.getString("origin"),
                        tripRs.getString("destination"),
                        tripRs.getDouble("income_usd")
                );

                try (PreparedStatement expenseStmt = conn.prepareStatement(expenseSql)) {
                    expenseStmt.setInt(1, tripId);
                    try (ResultSet expenseRs = expenseStmt.executeQuery()) {
                        while (expenseRs.next()) {
                            LocalDateTime dateAdded = null;
                            String rawDate = expenseRs.getString("date_added");
                            if (rawDate != null && !rawDate.isBlank()) {
                                dateAdded = LocalDateTime.parse(rawDate);
                            }
                            trip.addExpense(new expense(
                                    expenseRs.getInt("expense_id"),
                                    expenseRs.getString("description"),
                                    expenseRs.getDouble("local_amount"),
                                    expenseRs.getString("currency"),
                                    expenseRs.getDouble("rate_to_usd"),
                                    dateAdded
                            ));
                        }
                    }
                }
                return trip;
            }
        } catch (SQLException e) {
            System.err.println("Error loading trip with expenses: " + e.getMessage());
            return null;
        }
    }

    public ObservableList<expense> getExpensesForTrip(int tripId) {
        ObservableList<expense> expenses = FXCollections.observableArrayList();
        String sql = "SELECT expense_id, description, local_amount, currency, rate_to_usd, date_added FROM expenses WHERE trip_id = ? ORDER BY expense_id";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, tripId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    LocalDateTime dateAdded = null;
                    String rawDate = rs.getString("date_added");
                    if (rawDate != null && !rawDate.isBlank()) {
                        dateAdded = LocalDateTime.parse(rawDate);
                    }
                    expenses.add(new expense(
                            rs.getInt("expense_id"),
                            rs.getString("description"),
                            rs.getDouble("local_amount"),
                            rs.getString("currency"),
                            rs.getDouble("rate_to_usd"),
                            dateAdded
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error loading expenses for trip: " + e.getMessage());
        }
        return expenses;
    }

    public boolean addExpenseToTrip(int tripId, expense exp) {
        String sql = "INSERT INTO expenses(trip_id, description, local_amount, currency, rate_to_usd, date_added) VALUES(?,?,?,?,?,?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, tripId);
            pstmt.setString(2, exp.getDescription());
            pstmt.setDouble(3, exp.getLocalAmount());
            pstmt.setString(4, exp.getCurrency());
            pstmt.setDouble(5, exp.getRateToUsd());
            pstmt.setString(6, exp.getDateAdded().toString());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error adding expense to trip: " + e.getMessage());
            return false;
        }
    }

    public boolean saveEditedTrip(Trip trip) {
        if (trip == null || trip.getTripID() <= 0) {
            return false;
        }

        String updateTripSql = "UPDATE trips SET truck_vin = ?, origin = ?, destination = ?, income_usd = ? WHERE trip_id = ?";
        String deleteExpensesSql = "DELETE FROM expenses WHERE trip_id = ?";
        String insertExpenseSql = "INSERT INTO expenses(trip_id, description, local_amount, currency, rate_to_usd, date_added) VALUES(?,?,?,?,?,?)";

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement updateStmt = conn.prepareStatement(updateTripSql)) {
                updateStmt.setString(1, trip.getTruckVin());
                updateStmt.setString(2, trip.getOrigin());
                updateStmt.setString(3, trip.getDestination());
                updateStmt.setDouble(4, trip.getIncomeUsd());
                updateStmt.setInt(5, trip.getTripID());
                if (updateStmt.executeUpdate() <= 0) {
                    conn.rollback();
                    return false;
                }
            }

            try (PreparedStatement deleteStmt = conn.prepareStatement(deleteExpensesSql)) {
                deleteStmt.setInt(1, trip.getTripID());
                deleteStmt.executeUpdate();
            }

            try (PreparedStatement insertStmt = conn.prepareStatement(insertExpenseSql)) {
                for (expense exp : trip.getExpenses()) {
                    insertStmt.setInt(1, trip.getTripID());
                    insertStmt.setString(2, exp.getDescription());
                    insertStmt.setDouble(3, exp.getLocalAmount());
                    insertStmt.setString(4, exp.getCurrency());
                    insertStmt.setDouble(5, exp.getRateToUsd());
                    insertStmt.setString(6, exp.getDateAdded().toString());
                    insertStmt.addBatch();
                }
                insertStmt.executeBatch();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            System.err.println("Error saving edited trip: " + e.getMessage());
            return false;
        }
    }

    public boolean updateTrip(int tripId, String origin, String destination, double incomeUsd) {
        String sql = "UPDATE trips SET origin = ?, destination = ?, income_usd = ? WHERE trip_id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, origin);
            pstmt.setString(2, destination);
            pstmt.setDouble(3, incomeUsd);
            pstmt.setInt(4, tripId);

            int rowsAffected = pstmt.executeUpdate();
            System.out.println("Trip " + tripId + " updated successfully.");
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Error updating trip: " + e.getMessage());
            return false;
        }
    }

    public boolean updateExpense(int expenseId, String description, double localAmount, String currency, double rateToUsd) {
        String sql = "UPDATE expenses SET description = ?, local_amount = ?, currency = ?, rate_to_usd = ? WHERE expense_id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, description);
            pstmt.setDouble(2, localAmount);
            pstmt.setString(3, currency);
            pstmt.setDouble(4, rateToUsd);
            pstmt.setInt(5, expenseId);

            int rowsAffected = pstmt.executeUpdate();
            System.out.println("Expense " + expenseId + " updated successfully.");
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Error updating expense: " + e.getMessage());
            return false;
        }
    }

    public boolean deleteTrip(int tripId) {
        String deleteExpensesSql = "DELETE FROM expenses WHERE trip_id = ?";
        String deleteTripSql = "DELETE FROM trips WHERE trip_id = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false); // Start transaction

            try (PreparedStatement pstmt = conn.prepareStatement(deleteExpensesSql)) {
                pstmt.setInt(1, tripId);
                pstmt.executeUpdate();
            }

            try (PreparedStatement pstmt = conn.prepareStatement(deleteTripSql)) {
                pstmt.setInt(1, tripId);
                int rowsAffected = pstmt.executeUpdate();
                conn.commit();
                System.out.println("Trip " + tripId + " deleted successfully.");
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            System.err.println("Error deleting trip: " + e.getMessage());
            return false;
        }
    }

    public boolean deleteExpense(int expenseId) {
        String sql = "DELETE FROM expenses WHERE expense_id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, expenseId);
            int rowsAffected = pstmt.executeUpdate();
            System.out.println("Expense " + expenseId + " deleted successfully.");
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting expense: " + e.getMessage());
            return false;
        }
    }

    public ObservableList<TripReport> getTripReports() {
        ObservableList<TripReport> reports = FXCollections.observableArrayList();

        String sql = "SELECT t.trip_id, t.truck_vin, t.origin, t.destination, t.income_usd, " +
                "SUM(e.local_amount * e.rate_to_usd) as total_outcome " +
                "FROM trips t " +
                "LEFT JOIN expenses e ON t.trip_id = e.trip_id " +
                "GROUP BY t.trip_id";

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                TripReport report = new TripReport(
                        rs.getInt("trip_id"),
                        rs.getString("truck_vin"),
                        rs.getString("origin"),
                        rs.getString("destination"),
                        rs.getDouble("income_usd"),
                        rs.getDouble("total_outcome")
                );
                reports.add(report);
            }
        } catch (SQLException e) {
            System.out.println("Error generating report: " + e.getMessage());
        }
        return reports;

    }

    public ObservableList<TripReport> getTripsByVinAndDateRange(String truckVin, LocalDate startDate, LocalDate endDate) {
        ObservableList<TripReport> reports = FXCollections.observableArrayList();

        String sql = "SELECT t.trip_id, t.truck_vin, t.origin, t.destination, t.income_usd, " +
                "SUM(e.local_amount * e.rate_to_usd) as total_outcome " +
                "FROM trips t " +
                "LEFT JOIN expenses e ON t.trip_id = e.trip_id " +
                "WHERE t.truck_vin = ? AND DATE(e.date_added) BETWEEN ? AND ? " +
                "GROUP BY t.trip_id";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, truckVin);
            pstmt.setString(2, startDate.toString());
            pstmt.setString(3, endDate.toString());

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    double outcome = rs.getDouble("total_outcome");
                    TripReport report = new TripReport(
                            rs.getInt("trip_id"),
                            rs.getString("truck_vin"),
                            rs.getString("origin"),
                            rs.getString("destination"),
                            rs.getDouble("income_usd"),
                            outcome == 0 ? 0 : outcome
                    );
                    reports.add(report);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error fetching trips for VIN and date range: " + e.getMessage());
        }
        return reports;
    }

    public ObservableList<String> getExpensesByVinAndDateRange(String truckVin, LocalDate startDate, LocalDate endDate) {
        ObservableList<String> expenses = FXCollections.observableArrayList();

        String sql = "SELECT e.description, e.local_amount, e.currency, e.rate_to_usd, e.date_added, " +
                "t.origin, t.destination, t.trip_id " +
                "FROM expenses e " +
                "JOIN trips t ON e.trip_id = t.trip_id " +
                "WHERE t.truck_vin = ? AND DATE(e.date_added) BETWEEN ? AND ? " +
                "ORDER BY e.date_added DESC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, truckVin);
            pstmt.setString(2, startDate.toString());
            pstmt.setString(3, endDate.toString());

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String expenseInfo = String.format(
                            "[Trip %d] %s -> %s | %s: %.2f %s (USD: %.2f) | Date: %s",
                            rs.getInt("trip_id"),
                            rs.getString("origin"),
                            rs.getString("destination"),
                            rs.getString("description"),
                            rs.getDouble("local_amount"),
                            rs.getString("currency"),
                            rs.getDouble("local_amount") * rs.getDouble("rate_to_usd"),
                            rs.getString("date_added")
                    );
                    expenses.add(expenseInfo);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error fetching expenses for VIN and date range: " + e.getMessage());
        }
        return expenses;
    }

    public java.util.Map<String, Double> getTruckFinancialSummary(String truckVin, LocalDate startDate, LocalDate endDate) {
        java.util.Map<String, Double> summary = new java.util.HashMap<>();
        summary.put("totalExpenses", 0.0);
        summary.put("totalIncome", 0.0);
        summary.put("profit", 0.0);

        String sql = "SELECT SUM(t.income_usd) as total_income, " +
                "SUM(e.local_amount * e.rate_to_usd) as total_expenses " +
                "FROM trips t " +
                "LEFT JOIN expenses e ON t.trip_id = e.trip_id " +
                "WHERE t.truck_vin = ? AND DATE(e.date_added) BETWEEN ? AND ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, truckVin);
            pstmt.setString(2, startDate.toString());
            pstmt.setString(3, endDate.toString());

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    double totalIncome = rs.getDouble("total_income");
                    double totalExpenses = rs.getDouble("total_expenses");
                    summary.put("totalIncome", totalIncome);
                    summary.put("totalExpenses", Double.isNaN(totalExpenses) ? 0.0 : totalExpenses);
                    summary.put("profit", totalIncome - (Double.isNaN(totalExpenses) ? 0.0 : totalExpenses));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error fetching financial summary: " + e.getMessage());
        }
        return summary;
    }
}
