package com.pppr.stock_trading_app.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * DTO (not a JPA entity) — populated from Indian Stock Market API response.
 */
public class ExchangeData {

    private String exchangeId;
    private String exchangeName; // "NSE" or "BSE"
    private String stockId;
    private String tradingVolume;
    private double bidPrice;
    private double askPrice;

    public ExchangeData() {}

    // Method from class diagram
    @JsonIgnore
    public ExchangeData getExchangeInfo() {
        return this;
    }

    // Getters and Setters
    public String getExchangeId() { return exchangeId; }
    public void setExchangeId(String exchangeId) { this.exchangeId = exchangeId; }

    public String getExchangeName() { return exchangeName; }
    public void setExchangeName(String exchangeName) { this.exchangeName = exchangeName; }

    public String getStockId() { return stockId; }
    public void setStockId(String stockId) { this.stockId = stockId; }

    public String getTradingVolume() { return tradingVolume; }
    public void setTradingVolume(String tradingVolume) { this.tradingVolume = tradingVolume; }

    public double getBidPrice() { return bidPrice; }
    public void setBidPrice(double bidPrice) { this.bidPrice = bidPrice; }

    public double getAskPrice() { return askPrice; }
    public void setAskPrice(double askPrice) { this.askPrice = askPrice; }
}