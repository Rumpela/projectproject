package com.example.trucksmanagment.models;


import java.time.LocalDateTime;

public class expense {
    private int expenseId;
    private String description;
    private double localAmount;
    private String currency;
    private double rateToUsd;
    private LocalDateTime dateAdded;

    public expense(String description, double localAmount, String currency, double rateToUsd) {
        this(0, description, localAmount, currency, rateToUsd, LocalDateTime.now());
    }

    public expense(int expenseId, String description, double localAmount, String currency, double rateToUsd, LocalDateTime dateAdded) {
        this.expenseId = expenseId;
        this.description = description;
        this.localAmount = localAmount;
        this.currency = currency;
        this.rateToUsd = rateToUsd;
        this.dateAdded = dateAdded == null ? LocalDateTime.now() : dateAdded;// avtomaturad inishanvs expense damatebis dros
    }


    public int getExpenseId() { return expenseId; }

    public double getAmountInUsd() {
        return localAmount * rateToUsd;
    }


    public String getDescription() { return description; }
    public double getLocalAmount() { return localAmount; }
    public String getCurrency() { return currency; }
    public double getRateToUsd() { return rateToUsd; }
    public LocalDateTime getDateAdded() { return dateAdded; }

    public void setExpenseId(int expenseId) { this.expenseId = expenseId; }
    public void setDescription(String description) { this.description = description; }
    public void setLocalAmount(double localAmount) { this.localAmount = localAmount; }
    public void setCurrency(String currency) { this.currency = currency; }
    public void setRateToUsd(double rateToUsd) { this.rateToUsd = rateToUsd; }
    public void setDateAdded(LocalDateTime dateAdded) { this.dateAdded = dateAdded; }

    @Override
    public String toString() {
        return String.format("#%d %s: %.2f %s (Rate: %.4f) - Added: %s",
                expenseId, description, localAmount, currency, rateToUsd, dateAdded.toString());
    }
}