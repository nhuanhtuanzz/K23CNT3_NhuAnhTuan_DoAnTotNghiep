package com.electromart.dto;

import java.time.LocalDate;


public class SaleData {

    private LocalDate date;
    private double amount;   // amount of sales for the given month

    public SaleData() {}

    public SaleData(LocalDate date, double amount) {
        this.date = date;
        this.amount = amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }
}