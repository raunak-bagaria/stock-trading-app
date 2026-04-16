package com.pppr.stock_trading_app.model;

// 1. Add these JPA imports
import jakarta.persistence.Embeddable;
import jakarta.persistence.Column;
import jakarta.persistence.Transient;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * DTO (not a JPA entity) — populated from Indian Stock Market API response.
 */
@Embeddable
public class Fundamentals {
    
    @Column(name = "pe_ratio")
    private double peRatio;
    private double eps;
    @Column(name = "market_cap")
    private double marketCap;
    @Column(name = "book_value")
    private double bookValue;
    @Column(name = "dividend_yield")
    private double dividendYield;
    @Transient // Not persisted — column does not exist in the DB
    private double roe;

    public Fundamentals() {}

    // Method from class diagram
    @JsonIgnore
    public Fundamentals getFundamentalsData() {
        return this;
    }

    // Getters and Setters
    // public String getFundamentalsId() { return fundamentalsId; }
    // public void setFundamentalsId(String fundamentalsId) { this.fundamentalsId = fundamentalsId; }

    // public String getStockId() { return stockId; }
    // public void setStockId(String stockId) { this.stockId = stockId; }

    public double getPeRatio() { return peRatio; }
    public void setPeRatio(double peRatio) { this.peRatio = peRatio; }

    public double getEps() { return eps; }
    public void setEps(double eps) { this.eps = eps; }

    public double getMarketCap() { return marketCap; }
    public void setMarketCap(double marketCap) { this.marketCap = marketCap; }

    public double getBookValue() { return bookValue; }
    public void setBookValue(double bookValue) { this.bookValue = bookValue; }

    public double getDividendYield() { return dividendYield; }
    public void setDividendYield(double dividendYield) { this.dividendYield = dividendYield; }

    public double getRoe() { return roe; }
    public void setRoe(double roe) { this.roe = roe; }
}
