package com.example.trucksmanagment.models;

public class TripReport {
    private int tripId;
    private String truckVin;
    private String route; // "Origin -> Destination"
    private double incomeUsd;
    private double outcomeUsd; // Sum of all converted expenses
    private double profitUsd;

    public TripReport(int id, String vin, String from, String to, double income, double outcome) {
        this.tripId = id;
        this.truckVin = vin;
        this.route = from + " -> " + to;
        this.incomeUsd = income;
        this.outcomeUsd = outcome;
        this.profitUsd = income - outcome;
    }


    public int getTripId() { return tripId; }
    public String getTruckVin() { return truckVin; }
    public String getRoute() { return route; }
    public double getIncomeUsd() { return incomeUsd; }
    public double getOutcomeUsd() { return outcomeUsd; }
    public double getProfitUsd() { return profitUsd; }

}
