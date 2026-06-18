package com.example.trucksmanagment.models;

import java.util.ArrayList;
import java.util.List;

public class Trip {
    private Truck truck;
    private int tripID;
    private String truckVin;
    private String origin;
    private String destination;
    private double incomeUsd; //
    private List<expense> expenses;
    private List<Double> incomes;

    public Trip(String truckVin, String origin, String destination, double incomeUsd) {
        this.tripID = 0;
        this.truckVin = truckVin;
        this.origin = origin;
        this.destination = destination;
        this.incomeUsd = incomeUsd;
        this.expenses = new ArrayList<>();
        this.incomes = new ArrayList<>();
    }


    public Trip(int tripID, String truckVin, String origin, String destination, double incomeUsd) {
        this(truckVin, origin, destination, incomeUsd);
        this.tripID = tripID;
    }


    public void addExpense(expense expense) {
        this.expenses.add(expense);
    }
    public void addIncome(double income) {
        this.incomes.add(income);
    }

    public double getTotalExpensesUsd() {
        double total = 0;
        for (expense e : expenses) {
            total += e.getAmountInUsd();
        }
        return total;
    }


    public double getFinalProfitUsd() {
        return incomeUsd - getTotalExpensesUsd();
    }

    public int getTripID() { return tripID; }
    public void setTripID(int tripID) { this.tripID = tripID; }
    public String getTruckVin(){return truckVin; }
    public void setTruckVin(String truckVin) { this.truckVin = truckVin; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public double getIncomeUsd() { return incomeUsd; }
    public void setIncomeUsd(double incomeUsd) { this.incomeUsd = incomeUsd; }
    public List<expense> getExpenses() { return expenses; }

    @Override
    public String toString() {
        String idPart = tripID > 0 ? "Trip #" + tripID : "Draft Trip";
        return String.format("%s | %s -> %s | %s", idPart, origin, destination, truckVin);
    }
}