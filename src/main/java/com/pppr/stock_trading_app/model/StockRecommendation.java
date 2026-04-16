package com.pppr.stock_trading_app.model;

import java.util.List;

public class StockRecommendation {
    private String symbol;
    private String category;
    private String action; // STRONG BUY, BUY, HOLD, SELL, STRONG SELL
    private int confidenceScore; // 0-100
    private List<String> rationale;
    private boolean personalized;
    private double currentPrice; // live price from DB, used by frontend trade modal
    private long generatedAt;

    public StockRecommendation() {}

    public StockRecommendation(String symbol, String category, String action, int confidenceScore, List<String> rationale, boolean personalized) {
        this.symbol = symbol;
        this.category = category;
        this.action = action;
        this.confidenceScore = confidenceScore;
        this.rationale = rationale;
        this.personalized = personalized;
        this.generatedAt = System.currentTimeMillis();
    }

    public double getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(double currentPrice) { this.currentPrice = currentPrice; }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public int getConfidenceScore() {
        return confidenceScore;
    }

    public void setConfidenceScore(int confidenceScore) {
        this.confidenceScore = confidenceScore;
    }

    public List<String> getRationale() {
        return rationale;
    }

    public void setRationale(List<String> rationale) {
        this.rationale = rationale;
    }

    public boolean isPersonalized() {
        return personalized;
    }

    public void setPersonalized(boolean personalized) {
        this.personalized = personalized;
    }
}
