package com.pppr.stock_trading_app.model;

// import jakarta.persistence.*;


public class Fundamentals {

    private String fundamentalId;

    private double peRatio;
    private double eps;
    private double marketCap;
    private double bookValue;
    private double dividendYield;
    private double roe;

    private Stock stock;

    public Fundamentals() {}

    // Getters and Setters
    public String getFundamentalId() { return fundamentalId; }
    public void setFundamentalId(String fundamentalId) { this.fundamentalId = fundamentalId; }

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

    public Stock getStock() { return stock; }
    public void setStock(Stock stock) { this.stock = stock; }
}
