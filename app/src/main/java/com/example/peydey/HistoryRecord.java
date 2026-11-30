package com.example.peydey;

import java.io.Serializable;
import java.util.Locale;

public class HistoryRecord implements Serializable {

    private String id;
    private String category;
    private String date;
    private String timeSpent;
    private double moneyEarned;

    public HistoryRecord(String id, String category, String date, String timeSpent, double moneyEarned) {
        this.id = id;
        this.category = category;
        this.date = date;
        this.timeSpent = timeSpent;
        this.moneyEarned = moneyEarned;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getTimeSpent() {
        return timeSpent;
    }

    public void setTimeSpent(String timeSpent) {
        this.timeSpent = timeSpent;
    }

    public double getMoneyEarned() {
        return moneyEarned;
    }

    public void setMoneyEarned(double moneyEarned) {
        this.moneyEarned = moneyEarned;
    }

    public String getFormattedMoney() {
        return String.format(Locale.getDefault(), "R$: %.2f", moneyEarned);
    }
}
