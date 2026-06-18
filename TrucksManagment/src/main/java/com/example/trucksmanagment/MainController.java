package com.example.trucksmanagment;

import com.example.trucksmanagment.database.TruckDao;
import com.example.trucksmanagment.database.TripDao;
import com.example.trucksmanagment.models.Truck;
import com.example.trucksmanagment.models.Trip;
import com.example.trucksmanagment.models.TripReport;
import com.example.trucksmanagment.models.expense;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class MainController {
    // Trucks Tab
    @FXML private TextField truckVinField;
    @FXML private TextField truckLicensePlateField;
    @FXML private TextField truckModelField;
    @FXML private TextField truckDriverField;
    @FXML private ComboBox<String> truckStatusCombo;
    @FXML private TableView<Truck> trucksTable;
    @FXML private TableColumn<Truck, String> vinColumn;
    @FXML private TableColumn<Truck, String> licensePlateColumn;
    @FXML private TableColumn<Truck, String> modelColumn;
    @FXML private TableColumn<Truck, String> driverColumn;
    @FXML private TableColumn<Truck, String> statusColumn;

    // Trips Tab
    @FXML private ComboBox<Object> tripTruckVinCombo;
    @FXML private TextField tripOriginField;
    @FXML private TextField tripDestinationField;
    @FXML private TextField tripIncomeField;
    @FXML private TableView<TripReport> tripsTable;
    @FXML private TableColumn<TripReport, Integer> tripIdColumn;
    @FXML private TableColumn<TripReport, String> tripVinColumn;
    @FXML private TableColumn<TripReport, String> routeColumn;
    @FXML private TableColumn<TripReport, Double> incomeColumn;
    @FXML private TableColumn<TripReport, Double> expensesColumn;
    @FXML private TableColumn<TripReport, Double> profitColumn;

    // Expenses Tab
    @FXML private Label currentTripLabel;
    @FXML private ComboBox<TripReport> expenseTripSelector;
    @FXML private TextField expenseDescriptionField;
    @FXML private TextField expenseAmountField;
    @FXML private ComboBox<String> expenseCurrencyCombo;
    @FXML private TextField expenseRateField;
    @FXML private TableView<expense> expensesTable;
    @FXML private TableColumn<expense, Integer> expenseIdColumn;
    @FXML private TableColumn<expense, String> expenseDescriptionColumn;
    @FXML private TableColumn<expense, Double> expenseAmountColumn;
    @FXML private TableColumn<expense, String> expenseCurrencyColumn;
    @FXML private TableColumn<expense, Double> expenseRateColumn;
    @FXML private TableColumn<expense, String> expenseDateColumn;
    @FXML private TextArea expensesTextArea;

    // Analytics Tab
    @FXML private ComboBox<String> analyticsTruckVinCombo;
    @FXML private TextField analyticsStartDateField;
    @FXML private TextField analyticsEndDateField;
    @FXML private TextArea analyticsTextArea;

    // Status Label
    @FXML private Label statusLabel;

    // Data access objects
    private TruckDao truckDao;
    private TripDao tripDao;
    private Trip currentTrip; // Current trip being edited
    private ObservableList<Trip> openTrips;

    @FXML
    public void initialize() {
        truckDao = new TruckDao();
        tripDao = new TripDao();

        // Setup table columns
        setupTruckTable();
        setupTripsTable();

        // Load initial data
        refreshTrucks();
        refreshTrips();
        populateTruckVinCombos();
        setupExpenseTable();
        loadExpenseTripSelector();

        // Set default values
        if (expenseCurrencyCombo.getItems().isEmpty()) {
            expenseCurrencyCombo.setItems(FXCollections.observableArrayList("USD", "EUR", "GEL", "RUB"));
        }
        if (truckStatusCombo.getItems().isEmpty()) {
            truckStatusCombo.setItems(FXCollections.observableArrayList("Active", "Inactive", "Maintenance"));
        }
        expenseRateField.setText("1.0");

        updateStatus("Application initialized");
    }

    private void setupExpenseTable() {
        if (expensesTable == null) {
            return;
        }
        expenseIdColumn.setCellValueFactory(new PropertyValueFactory<>("expenseId"));
        expenseDescriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
        expenseAmountColumn.setCellValueFactory(new PropertyValueFactory<>("localAmount"));
        expenseCurrencyColumn.setCellValueFactory(new PropertyValueFactory<>("currency"));
        expenseRateColumn.setCellValueFactory(new PropertyValueFactory<>("rateToUsd"));
        expenseDateColumn.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                cell.getValue().getDateAdded() == null ? "" : cell.getValue().getDateAdded().toString()));

        expensesTable.setOnMouseClicked(event -> {
            expense selected = expensesTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                expenseDescriptionField.setText(selected.getDescription());
                expenseAmountField.setText(String.valueOf(selected.getLocalAmount()));
                expenseCurrencyCombo.setValue(selected.getCurrency());
                expenseRateField.setText(String.valueOf(selected.getRateToUsd()));
            }
        });
    }

    private void loadExpenseTripSelector() {
        if (expenseTripSelector == null) {
            return;
        }
        ObservableList<TripReport> reports = tripDao.getTripReports();
        expenseTripSelector.setItems(reports);
        expenseTripSelector.setOnAction(e -> onSelectExpenseTrip());
    }

    @FXML
    protected void onSelectExpenseTrip() {
        TripReport selected = expenseTripSelector.getValue();
        if (selected == null) {
            return;
        }

        Trip loaded = tripDao.loadTripWithExpenses(selected.getTripId());
        if (loaded == null) {
            showAlert("Error", "Could not load the selected trip");
            return;
        }

        currentTrip = loaded;
        currentTripLabel.setText("Current Trip: #" + loaded.getTripID() + " | " + loaded.getTruckVin());
        refreshExpenses();
        updateStatus("Loaded trip #" + loaded.getTripID());
    }

    // =============== TRUCKS TAB METHODS ===============

    private void setupTruckTable() {
        vinColumn.setCellValueFactory(new PropertyValueFactory<>("vin"));
        licensePlateColumn.setCellValueFactory(new PropertyValueFactory<>("licensePlate"));
        modelColumn.setCellValueFactory(new PropertyValueFactory<>("model"));
        driverColumn.setCellValueFactory(new PropertyValueFactory<>("currentDriver"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
    }

    @FXML
    protected void onAddTruck() {
        String vin = truckVinField.getText().trim();
        String licensePlate = truckLicensePlateField.getText().trim();
        String model = truckModelField.getText().trim();
        String driver = truckDriverField.getText().trim();
        String status = truckStatusCombo.getValue();

        if (vin.isEmpty() || licensePlate.isEmpty() || model.isEmpty() || driver.isEmpty() || status == null) {
            showAlert("Validation Error", "Please fill in all fields");
            return;
        }

        try {
            Truck truck = new Truck(vin, licensePlate, model, driver, status);
            truckDao.addTruck(truck);
            updateStatus("Truck added successfully: " + vin);
            clearTruckFields();
            refreshTrucks();
            populateTruckVinCombos();
        } catch (Exception e) {
            showAlert("Error", "Failed to add truck: " + e.getMessage());
            updateStatus("Error adding truck");
        }
    }

    @FXML
    protected void onRefreshTrucks() {
        refreshTrucks();
        updateStatus("Trucks list refreshed");
    }

    @FXML
    protected void onEditTruck() {
        Truck selectedTruck = trucksTable.getSelectionModel().getSelectedItem();
        if (selectedTruck == null) {
            showAlert("Error", "Please select a truck to edit");
            return;
        }

        // Create a custom edit dialog
        Dialog<Truck> dialog = new Dialog<>();
        dialog.setTitle("Edit Truck");
        dialog.setHeaderText("Edit Truck Information for: " + selectedTruck.getVin());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField vinField = new TextField(selectedTruck.getVin());
        vinField.setDisable(true); // VIN cannot be changed
        TextField licensePlateField = new TextField(selectedTruck.getLicensePlate());
        TextField modelField = new TextField(selectedTruck.getTruckModel());
        TextField driverField = new TextField(selectedTruck.getCurrentDriver());
        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.setItems(FXCollections.observableArrayList("Active", "Inactive", "Maintenance"));
        statusCombo.setValue(selectedTruck.getStatus());

        grid.add(new Label("VIN:"), 0, 0);
        grid.add(vinField, 1, 0);
        grid.add(new Label("License Plate:"), 0, 1);
        grid.add(licensePlateField, 1, 1);
        grid.add(new Label("Model:"), 0, 2);
        grid.add(modelField, 1, 2);
        grid.add(new Label("Driver:"), 0, 3);
        grid.add(driverField, 1, 3);
        grid.add(new Label("Status:"), 0, 4);
        grid.add(statusCombo, 1, 4);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        var result = dialog.showAndWait();
        if (result.isPresent()) {
            try {
                boolean success = truckDao.updateTruck(
                        selectedTruck.getVin(),
                        licensePlateField.getText().trim(),
                        modelField.getText().trim(),
                        driverField.getText().trim(),
                        statusCombo.getValue()
                );

                if (success) {
                    showAlert("Success", "Truck updated successfully!");
                    refreshTrucks();
                    updateStatus("Truck " + selectedTruck.getVin() + " updated");
                } else {
                    showAlert("Error", "Failed to update truck");
                }
            } catch (Exception e) {
                showAlert("Error", "Error updating truck: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void onDeleteTruck() {
        Truck selectedTruck = trucksTable.getSelectionModel().getSelectedItem();
        if (selectedTruck == null) {
            showAlert("Error", "Please select a truck to delete");
            return;
        }

        // Show confirmation dialog
        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Confirm Deletion");
        confirmDialog.setHeaderText("Delete Truck?");
        confirmDialog.setContentText(
                String.format("Are you sure you want to delete this truck?\n\nVIN: %s\nLicense Plate: %s\nModel: %s\nDriver: %s\nStatus: %s",
                        selectedTruck.getVin(),
                        selectedTruck.getLicensePlate(),
                        selectedTruck.getTruckModel(),
                        selectedTruck.getCurrentDriver(),
                        selectedTruck.getStatus())
        );

        var result = confirmDialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                boolean success = truckDao.deleteTruck(selectedTruck.getVin());
                if (success) {
                    showAlert("Success", "Truck deleted successfully!");
                    refreshTrucks();
                    populateTruckVinCombos();
                    updateStatus("Truck " + selectedTruck.getVin() + " deleted");
                } else {
                    showAlert("Error", "Failed to delete truck");
                }
            } catch (Exception e) {
                showAlert("Error", "Error deleting truck: " + e.getMessage());
            }
        }
    }

    private void refreshTrucks() {
        try {
            List<Truck> trucks = truckDao.getAllTrucks();
            trucksTable.setItems(FXCollections.observableArrayList(trucks));
        } catch (Exception e) {
            showAlert("Error", "Failed to load trucks: " + e.getMessage());
        }
    }

    private void clearTruckFields() {
        truckVinField.clear();
        truckLicensePlateField.clear();
        truckModelField.clear();
        truckDriverField.clear();
        truckStatusCombo.setValue(null);
    }

    // =============== TRIPS TAB METHODS ===============

    private void setupTripsTable() {
        tripIdColumn.setCellValueFactory(new PropertyValueFactory<>("tripId"));
        tripVinColumn.setCellValueFactory(new PropertyValueFactory<>("truckVin"));
        routeColumn.setCellValueFactory(new PropertyValueFactory<>("route"));
        incomeColumn.setCellValueFactory(new PropertyValueFactory<>("incomeUsd"));
        expensesColumn.setCellValueFactory(new PropertyValueFactory<>("outcomeUsd"));
        profitColumn.setCellValueFactory(new PropertyValueFactory<>("profitUsd"));
    }

    @FXML
    protected void onCreateTrip() {
        String truckVin = tripTruckVinCombo.getValue().toString();
        String origin = tripOriginField.getText().trim();
        String destination = tripDestinationField.getText().trim();
        String incomeStr = tripIncomeField.getText().trim();

        if (truckVin == null || origin.isEmpty() || destination.isEmpty() || incomeStr.isEmpty()) {
            showAlert("Validation Error", "Please fill in all fields");
            return;
        }

        try {
            double income = Double.parseDouble(incomeStr);
            currentTrip = new Trip(truckVin, origin, destination, income);

            updateStatus("Trip created (not yet saved to DB). Add expenses and save.");
            clearTripFields();
            currentTripLabel.setText("Current Trip ID: New Trip (" + truckVin + ")");
            showAlert("Success", "Trip created. You can now add expenses to it.");
        } catch (NumberFormatException e) {
            showAlert("Error", "Income must be a valid number");
        }
    }

    @FXML
    protected void onRefreshTrips() {
        refreshTrips();
        updateStatus("Trips list refreshed");
    }

    @FXML
    protected void onEditTrip() {
        TripReport selectedTrip = tripsTable.getSelectionModel().getSelectedItem();
        if (selectedTrip == null) {
            showAlert("Error", "Please select a trip to edit");
            return;
        }

        // Create a custom edit dialog
        Dialog<TripReport> dialog = new Dialog<>();
        dialog.setTitle("Edit Trip");
        dialog.setHeaderText("Edit Trip Information for Trip #" + selectedTrip.getTripId());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        Label tripIdLabel = new Label("Trip ID: " + selectedTrip.getTripId());
        Label vinLabel = new Label("Truck VIN: " + selectedTrip.getTruckVin());
        TextField originField = new TextField(selectedTrip.getRoute().split(" -> ")[0]);
        TextField destinationField = new TextField(selectedTrip.getRoute().split(" -> ")[1]);
        TextField incomeField = new TextField(String.valueOf(selectedTrip.getIncomeUsd()));

        grid.add(tripIdLabel, 0, 0);
        grid.add(vinLabel, 0, 1);
        grid.add(new Label("Origin:"), 0, 2);
        grid.add(originField, 1, 2);
        grid.add(new Label("Destination:"), 0, 3);
        grid.add(destinationField, 1, 3);
        grid.add(new Label("Income (USD):"), 0, 4);
        grid.add(incomeField, 1, 4);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        var result = dialog.showAndWait();
        if (result.isPresent()) {
            try {
                double income = Double.parseDouble(incomeField.getText().trim());
                boolean success = tripDao.updateTrip(
                        selectedTrip.getTripId(),
                        originField.getText().trim(),
                        destinationField.getText().trim(),
                        income
                );

                if (success) {
                    showAlert("Success", "Trip updated successfully!");
                    refreshTrips();
                    updateStatus("Trip " + selectedTrip.getTripId() + " updated");
                } else {
                    showAlert("Error", "Failed to update trip");
                }
            } catch (NumberFormatException e) {
                showAlert("Error", "Income must be a valid number");
            } catch (Exception e) {
                showAlert("Error", "Error updating trip: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void onDeleteTrip() {
        TripReport selectedTrip = tripsTable.getSelectionModel().getSelectedItem();
        if (selectedTrip == null) {
            showAlert("Error", "Please select a trip to delete");
            return;
        }

        // Show confirmation dialog
        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Confirm Deletion");
        confirmDialog.setHeaderText("Delete Trip?");
        confirmDialog.setContentText(
                String.format("Are you sure you want to delete Trip %d (%s)?\n\nIncome: $%.2f\nExpenses: $%.2f\n\nThis will also delete all expenses associated with this trip.",
                        selectedTrip.getTripId(),
                        selectedTrip.getRoute(),
                        selectedTrip.getIncomeUsd(),
                        selectedTrip.getOutcomeUsd())
        );

        var result = confirmDialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                boolean success = tripDao.deleteTrip(selectedTrip.getTripId());
                if (success) {
                    showAlert("Success", "Trip deleted successfully!");
                    refreshTrips();
                    updateStatus("Trip " + selectedTrip.getTripId() + " deleted");
                } else {
                    showAlert("Error", "Failed to delete trip");
                }
            } catch (Exception e) {
                showAlert("Error", "Error deleting trip: " + e.getMessage());
            }
        }
    }

    private void refreshTrips() {
        try {
            var trips = tripDao.getTripReports();
            tripsTable.setItems(trips);
        } catch (Exception e) {
            showAlert("Error", "Failed to load trips: " + e.getMessage());
        }
    }

    private void clearTripFields() {
        tripOriginField.clear();
        tripDestinationField.clear();
        tripIncomeField.clear();
        tripTruckVinCombo.setValue(null);
    }

    // =============== EXPENSES TAB METHODS ===============

    @FXML
    protected void onAddExpense() {
        if (currentTrip == null) {
            showAlert("Error", "Please select or create a trip first");
            return;
        }

        String description = expenseDescriptionField.getText().trim();
        String amountStr = expenseAmountField.getText().trim();
        String currency = expenseCurrencyCombo.getValue();
        String rateStr = expenseRateField.getText().trim();

        if (description.isEmpty() || amountStr.isEmpty() || currency == null || rateStr.isEmpty()) {
            showAlert("Validation Error", "Please fill in all expense fields");
            return;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            double rate = Double.parseDouble(rateStr);

            expense exp = new expense(description, amount, currency, rate);
            currentTrip.addExpense(exp);

            clearExpenseFields();
            refreshExpenses();
            updateStatus("Expense added to trip");
        } catch (NumberFormatException e) {
            showAlert("Error", "Amount and rate must be valid numbers");
        }
    }

    @FXML
    protected void onRefreshExpenses() {
        refreshExpenses();
        updateStatus("Expenses refreshed");
    }

    @FXML
    protected void onClearExpenses() {
        if (currentTrip == null) {
            showAlert("Error", "No trip to clear expenses from");
            return;
        }

        if (currentTrip.getExpenses().isEmpty()) {
            showAlert("Info", "Trip has no expenses to clear");
            return;
        }

        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Confirm");
        confirmDialog.setHeaderText("Clear All Expenses?");
        confirmDialog.setContentText("Are you sure you want to remove all expenses from this trip?");

        var result = confirmDialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            currentTrip.getExpenses().clear();
            refreshExpenses();
            updateStatus("All expenses cleared from current trip");
        }
    }

    @FXML
    protected void onEditSelectedExpense() {
        if (currentTrip == null) {
            showAlert("Error", "Select a trip first");
            return;
        }

        expense selectedExpense = expensesTable == null ? null : expensesTable.getSelectionModel().getSelectedItem();
        if (selectedExpense == null) {
            showAlert("Error", "Please select an expense to edit");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Expense");
        dialog.setHeaderText("Edit Expense #" + selectedExpense.getExpenseId() + " for Trip #" + currentTrip.getTripID());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField descField = new TextField(selectedExpense.getDescription());
        TextField amountField = new TextField(String.valueOf(selectedExpense.getLocalAmount()));
        ComboBox<String> currencyCombo = new ComboBox<>(FXCollections.observableArrayList("USD", "EUR", "GEL", "RUB"));
        currencyCombo.setValue(selectedExpense.getCurrency());
        TextField rateField = new TextField(String.valueOf(selectedExpense.getRateToUsd()));

        grid.add(new Label("Description:"), 0, 0);
        grid.add(descField, 1, 0);
        grid.add(new Label("Amount:"), 0, 1);
        grid.add(amountField, 1, 1);
        grid.add(new Label("Currency:"), 0, 2);
        grid.add(currencyCombo, 1, 2);
        grid.add(new Label("Rate to USD:"), 0, 3);
        grid.add(rateField, 1, 3);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                selectedExpense.setDescription(descField.getText().trim());
                selectedExpense.setLocalAmount(Double.parseDouble(amountField.getText().trim()));
                selectedExpense.setCurrency(currencyCombo.getValue());
                selectedExpense.setRateToUsd(Double.parseDouble(rateField.getText().trim()));
                refreshExpenses();
                updateStatus("Expense updated in current trip");
            } catch (NumberFormatException ex) {
                showAlert("Error", "Amount and rate must be valid numbers");
            }
        }
    }

    @FXML
    protected void onDeleteSelectedExpense() {
        if (currentTrip == null) {
            showAlert("Error", "Select a trip first");
            return;
        }

        expense selectedExpense = expensesTable == null ? null : expensesTable.getSelectionModel().getSelectedItem();
        if (selectedExpense == null) {
            showAlert("Error", "Please select an expense to delete");
            return;
        }

        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Delete Expense");
        confirmDialog.setHeaderText("Delete expense #" + selectedExpense.getExpenseId() + "?");
        confirmDialog.setContentText(selectedExpense.toString());

        if (confirmDialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            currentTrip.getExpenses().remove(selectedExpense);
            refreshExpenses();
            updateStatus("Expense deleted from current trip");
        }
    }

    private void refreshExpenses() {
        if (currentTrip == null) {
            expensesTextArea.setText("No trip selected. Create a trip first.");
            if (expensesTable != null) {
                expensesTable.setItems(FXCollections.observableArrayList());
            }
            return;
        }

        if (expensesTable != null) {
            expensesTable.setItems(FXCollections.observableArrayList(currentTrip.getExpenses()));
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Trip: #").append(currentTrip.getTripID()).append(" / ").append(currentTrip.getTruckVin())
                .append(" (").append(currentTrip.getOrigin()).append(" -> ")
                .append(currentTrip.getDestination()).append(")\n");
        sb.append("Income: $").append(String.format("%.2f", currentTrip.getIncomeUsd())).append("\n\n");
        sb.append("Expenses:\n");

        if (currentTrip.getExpenses().isEmpty()) {
            sb.append("  No expenses yet\n");
        } else {
            for (expense exp : currentTrip.getExpenses()) {
                sb.append("  - ").append(exp).append("\n");
            }
        }

        sb.append("\n--- Summary ---\n");
        sb.append("Total Expenses: $").append(String.format("%.2f", currentTrip.getTotalExpensesUsd())).append("\n");
        sb.append("Profit: $").append(String.format("%.2f", currentTrip.getFinalProfitUsd())).append("\n");
        sb.append("\n[Use Save Trip to store corrections, or select another trip from the dropdown]");

        expensesTextArea.setText(sb.toString());
    }

    private void clearExpenseFields() {
        expenseDescriptionField.clear();
        expenseAmountField.clear();
        expenseRateField.setText("1.0");
        expenseCurrencyCombo.setValue("USD");
    }

    @FXML
    protected void onSaveTrip() {
        if (currentTrip == null) {
            showAlert("Error", "No trip to save. Create a trip first.");
            return;
        }

        try {
            boolean success;
            if (currentTrip.getTripID() > 0) {
                success = tripDao.saveEditedTrip(currentTrip);
            } else {
                if (currentTrip.getExpenses().isEmpty()) {
                    showAlert("Warning", "Trip has no expenses. Do you want to save it anyway?");
                }
                tripDao.addFullTrip(currentTrip);
                success = true;
            }

            if (!success) {
                showAlert("Error", "Failed to save trip");
                return;
            }

            showAlert("Success", "Trip and expenses saved to database successfully!");
            refreshTrips();
            loadExpenseTripSelector();
            if (currentTrip.getTripID() == 0) {
                currentTrip = null;
                currentTripLabel.setText("Current Trip ID: None");
                expensesTextArea.setText("Trip saved! Create a new trip or select another trip to continue.");
            }
            updateStatus("Trip saved successfully");
        } catch (SQLException e) {
            showAlert("Error", "Failed to save trip: " + e.getMessage());
            updateStatus("Error saving trip");
        }
    }

    // =============== ANALYTICS TAB METHODS ===============

    @FXML
    protected void onGenerateReport() {
        String truckVin = analyticsTruckVinCombo.getValue();
        String startDateStr = analyticsStartDateField.getText().trim();
        String endDateStr = analyticsEndDateField.getText().trim();

        if (truckVin == null || startDateStr.isEmpty() || endDateStr.isEmpty()) {
            showAlert("Validation Error", "Please select truck and fill date fields");
            return;
        }

        try {
            LocalDate startDate = LocalDate.parse(startDateStr);
            LocalDate endDate = LocalDate.parse(endDateStr);

            var expenses = tripDao.getExpensesByVinAndDateRange(truckVin, startDate, endDate);
            var trips = tripDao.getTripsByVinAndDateRange(truckVin, startDate, endDate);
            var summary = tripDao.getTruckFinancialSummary(truckVin, startDate, endDate);

            StringBuilder sb = new StringBuilder();
            sb.append("=== FINANCIAL REPORT ===\n");
            sb.append("Truck VIN: ").append(truckVin).append("\n");
            sb.append("Period: ").append(startDate).append(" to ").append(endDate).append("\n\n");

            sb.append("--- Trips ---\n");
            if (trips.isEmpty()) {
                sb.append("No trips found for this period.\n\n");
            } else {
                for (var trip : trips) {
                    sb.append(String.format("Trip %d: %s | Income: $%.2f | Expenses: $%.2f | Profit: $%.2f\n",
                            trip.getTripId(), trip.getRoute(), trip.getIncomeUsd(),
                            trip.getOutcomeUsd(), trip.getProfitUsd()));
                }
            }

            sb.append("\n--- All Expenses ---\n");
            if (expenses.isEmpty()) {
                sb.append("No expenses found for this period.\n\n");
            } else {
                for (String expense : expenses) {
                    sb.append(expense).append("\n");
                }
            }

            sb.append("\n--- Summary ---\n");
            sb.append(String.format("Total Income: $%.2f\n", summary.get("totalIncome")));
            sb.append(String.format("Total Expenses: $%.2f\n", summary.get("totalExpenses")));
            sb.append(String.format("Total Profit: $%.2f\n", summary.get("profit")));

            analyticsTextArea.setText(sb.toString());
            updateStatus("Report generated successfully");
        } catch (Exception e) {
            showAlert("Error", "Failed to generate report: " + e.getMessage());
            updateStatus("Error generating report");
        }
    }

    // =============== UTILITY METHODS ===============

    private void populateTruckVinCombos() {
        try {
            List<Truck> trucks = truckDao.getAllTrucks();
            List<String> vins = new java.util.ArrayList<>();
            for (Truck truck : trucks) {
                vins.add(truck.getVin());
            }
            tripTruckVinCombo.setItems(FXCollections.observableArrayList(vins));
            analyticsTruckVinCombo.setItems(FXCollections.observableArrayList(vins));
        } catch (Exception e) {
            showAlert("Error", "Failed to load truck VINs: " + e.getMessage());
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void updateStatus(String message) {
        statusLabel.setText("Status: " + message);
    }
}
