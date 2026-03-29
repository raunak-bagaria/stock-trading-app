package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "investors")
public class Investor extends User {

    private String bankDetails;
    private Double portfolioValue;

    // Relationship: One Investor can have many Orders
    @OneToMany(mappedBy = "investor", cascade = CascadeType.ALL)
    private List<Order> orders;

    public Investor() {}

    // Getters and Setters
    public String getBankDetails() { return bankDetails; }
    public void setBankDetails(String bankDetails) { this.bankDetails = bankDetails; }

    public Double getPortfolioValue() { return portfolioValue; }
    public void setPortfolioValue(Double portfolioValue) { this.portfolioValue = portfolioValue; }

    public List<Order> getOrders() { return orders; }
    public void setOrders(List<Order> orders) { this.orders = orders; }
}