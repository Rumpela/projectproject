package com.example.trucksmanagment.database;

import com.example.trucksmanagment.models.Truck;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.sql.*;

public class TruckDao {

    public void addTruck(Truck truck) {
        String sql = "INSERT INTO trucks(vin, license_plate, model, driver, status) VALUES(?,?,?,?,?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, truck.getVin());
            pstmt.setString(2, truck.getLicensePlate());
            pstmt.setString(3, truck.getTruckModel());
            pstmt.setString(4, truck.getCurrentDriver());
            pstmt.setString(5, truck.getStatus());

            pstmt.executeUpdate();
            System.out.println("Truck saved to database!");
        } catch (SQLException e) {
            System.out.println("Error saving truck: " + e.getMessage());
        }
    }

    public ObservableList<Truck> getAllTrucks() {
        ObservableList<Truck> truckList = FXCollections.observableArrayList();
        String sql = "SELECT * FROM trucks";

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

                while (rs.next()) {
                    Truck truck = new Truck(
                            rs.getString("vin"),
                            rs.getString("license_plate"),
                            rs.getString("model"),
                            rs.getString("driver"),
                            rs.getString("status")
                    );
                    truckList.add(truck);
                }
            }
        catch(SQLException e){
            System.out.println("Error" + e.getMessage());
        }
        return truckList;
    }

    /**
     * Update truck information
     * @param vin The VIN of the truck to update
     * @param licensePlate New license plate
     * @param model New model
     * @param driver New driver
     * @param status New status
     * @return true if update was successful
     */
    public boolean updateTruck(String vin, String licensePlate, String model, String driver, String status) {
        String sql = "UPDATE trucks SET license_plate = ?, model = ?, driver = ?, status = ? WHERE vin = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, licensePlate);
            pstmt.setString(2, model);
            pstmt.setString(3, driver);
            pstmt.setString(4, status);
            pstmt.setString(5, vin);

            int rowsAffected = pstmt.executeUpdate();
            System.out.println("Truck " + vin + " updated successfully.");
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Error updating truck: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update only the driver of a truck
     * @param vin The VIN of the truck
     * @param newDriver The new driver name
     * @return true if update was successful
     */
    public boolean updateDriver(String vin, String newDriver) {
        String sql = "UPDATE trucks SET driver = ? WHERE vin = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newDriver);
            pstmt.setString(2, vin);

            int rowsAffected = pstmt.executeUpdate();
            System.out.println("Driver for truck " + vin + " updated to: " + newDriver);
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Error updating driver: " + e.getMessage());
            return false;
        }
    }

    /**
     * Delete a truck by VIN
     * @param vin The VIN of the truck to delete
     * @return true if deletion was successful, false otherwise
     */
    public boolean deleteTruck(String vin) {
        String sql = "DELETE FROM trucks WHERE vin = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, vin);
            int rowsAffected = pstmt.executeUpdate();
            System.out.println("Truck " + vin + " deleted successfully.");
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting truck: " + e.getMessage());
            return false;
        }
    }

}
