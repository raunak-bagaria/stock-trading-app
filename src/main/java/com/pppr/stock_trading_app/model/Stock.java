package com.pppr.stock_trading_app.model;

// import jakarta.persistence.*;


public class Stock {

    private String symbol;
    private String companyName;
    private Double currentPrice;
    private double previousClose;
    private long volume;
    private Double marketCap;
    private String sector;

    private PriceChart priceChart;
    private Fundamentals fundamentals;
    private ExpertRating expertRating;
    private ExchangeData exchangeData;

    public Stock() {}

    public Stock getStockDetails() {
        // In a real app, this might return a specific 'StockDetails' DTO
        // or just return 'this' instance.
        return this;
    }

    public PriceChart getPriceChart() {
        return priceChart;
    }

    public Fundamentals getFundamentals() {
        return fundamentals;
    }

    public ExpertRating getExpertRatings() {
        return expertRating;
    }

    public ExchangeData getExchangeData() {
        return exchangeData;
    }

    // Getters and Setters
    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public Double getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(Double currentPrice) { this.currentPrice = currentPrice; }

    public double getPreviousClose() { return previousClose; }
    public void setPreviousClose(double previousClose) { this.previousClose = previousClose; }

    public long getVolume() { return volume; }
    public void setVolume(long volume) { this.volume = volume; }

    public Double getMarketCap() { return marketCap; }
    public void setMarketCap(Double marketCap) { this.marketCap = marketCap; }

    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }
}