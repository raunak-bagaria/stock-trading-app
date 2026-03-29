package com.pppr.stock_trading_app.model;

// import jakarta.persistence.*;

public class ExchangeData {

    private String exchangeId;

    private String exchangeName; // e.g., "NSE", "BSE", "NASDAQ"
    private long tradingVolume;
    private double bidPrice;
    private double askPrice;

    private Stock stock;

    public ExchangeData() {}

    // Getters and Setters
    public String getExchangeId() { return exchangeId; }
    public void setExchangeId(String exchangeId) { this.exchangeId = exchangeId; }

    public String getExchangeName() { return exchangeName; }
    public void setExchangeName(String exchangeName) { this.exchangeName = exchangeName; }

    public long getTradingVolume() { return tradingVolume; }
    public void setTradingVolume(long tradingVolume) { this.tradingVolume = tradingVolume; }

    public double getBidPrice() { return bidPrice; }
    public void setBidPrice(double bidPrice) { this.bidPrice = bidPrice; }

    public double getAskPrice() { return askPrice; }
    public void setAskPrice(double askPrice) { this.askPrice = askPrice; }

    public Stock getStock() { return stock; }
    public void setStock(Stock stock) { this.stock = stock; }
}