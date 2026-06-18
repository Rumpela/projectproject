package com.example.trucksmanagment.database;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String URL = "jdbc:sqlite:truck_management.db";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    public static void initializeDatabase() {
        String createTableSQL = "CREATE TABLE IF NOT EXISTS trucks (" +
                "vin TEXT PRIMARY KEY," +
                "license_plate TEXT NOT NULL," +
                "model TEXT," +
                "driver TEXT," +
                "status TEXT" +
                ");";

        String createTripsTable = "CREATE TABLE IF NOT EXISTS trips (" +
                "trip_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "truck_vin TEXT," +
                "origin TEXT," +
                "destination TEXT," +
                "income_usd REAL," +
                "FOREIGN KEY (truck_vin) REFERENCES trucks(vin));";

        String createExpensesTable = "CREATE TABLE IF NOT EXISTS expenses (" +
                "expense_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "trip_id INTEGER," +
                "description TEXT," +
                "local_amount REAL," +
                "currency TEXT," +
                "rate_to_usd REAL," +
                "date_added TEXT," +
                "FOREIGN KEY (trip_id) REFERENCES trips(trip_id));";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createTableSQL);
            stmt.execute(createTripsTable);
            stmt.execute(createExpensesTable);
            System.out.println("Database initialized and table is ready.");
        } catch (SQLException e) {
            System.out.println("Error initializing database: " + e.getMessage());
        }
    }
}

