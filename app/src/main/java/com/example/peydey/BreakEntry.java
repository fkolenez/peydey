package com.example.peydey;

import java.io.Serializable;

public class BreakEntry implements Serializable {

    private long id;
    private long userId;
    private String category;
    private String startedAt;
    private int durationSec;
    private double calculatedValue;

    public BreakEntry(long id, long userId, String category, String startedAt, int durationSec, double calculatedValue) {
        this.id = id;
        this.userId = userId;
        this.category = category;
        this.startedAt = startedAt;
        this.durationSec = durationSec;
        this.calculatedValue = calculatedValue;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(String startedAt) {
        this.startedAt = startedAt;
    }

    public int getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(int durationSec) {
        this.durationSec = durationSec;
    }

    public double getCalculatedValue() {
        return calculatedValue;
    }

    public void setCalculatedValue(double calculatedValue) {
        this.calculatedValue = calculatedValue;
    }

    public String getFormattedDuration() {
        int minutes = durationSec / 60;
        int seconds = durationSec % 60;
        if (minutes > 0 && seconds > 0) {
            return minutes + "m " + seconds + "s";
        } else if (minutes > 0) {
            return minutes + "m";
        } else {
            return seconds + "s";
        }
    }
}
