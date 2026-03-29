package com.pppr.stock_trading_app.model;

// import jakarta.persistence.*;
import java.util.List;


public class PriceChart {
    
    private String chartId;
    private String timeframe; // e.g., "1D", "1W", "1M"
    private String stockSymbol;
    private List<String> dataPoints; 

    public PriceChart() {}

    // Method from diagram
    public String getChartData() {
        return "Chart data for " + timeframe;
    }

    // Getters and Setters
    public String getChartId() { return chartId; }
    public void setChartId(String chartId) { this.chartId = chartId; }

    public String getTimeframe() { return timeframe; }
    public void setTimeframe(String timeframe) { this.timeframe = timeframe; }

    public String getStockSymbol() { return stockSymbol; }
    public void setStockSymbol(String stockSymbol) { this.stockSymbol = stockSymbol; }

    public List<String> getDataPoints() { return dataPoints; }
    public void setDataPoints(List<String> dataPoints) { this.dataPoints = dataPoints; }
}
