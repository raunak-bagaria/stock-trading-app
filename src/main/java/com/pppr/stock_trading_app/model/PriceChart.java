package com.pppr.stock_trading_app.model;

import java.util.List;

/**
 * DTO (not a JPA entity) — populated from Indian Stock Market API response.
 */
public class PriceChart {

    private String chartId;
    private String stockId;
    private String timeframe; // e.g., "1D", "1W", "1M"
    private List<DataPoint> dataPoints;

    public PriceChart() {}

    // Method from class diagram
    public String getChartData() {
        return "Chart data for " + timeframe;
    }

    public void plotChart() {
        // Handled by frontend charting library
    }

    // Getters and Setters
    public String getChartId() { return chartId; }
    public void setChartId(String chartId) { this.chartId = chartId; }

    public String getStockId() { return stockId; }
    public void setStockId(String stockId) { this.stockId = stockId; }

    public String getTimeframe() { return timeframe; }
    public void setTimeframe(String timeframe) { this.timeframe = timeframe; }

    public List<DataPoint> getDataPoints() { return dataPoints; }
    public void setDataPoints(List<DataPoint> dataPoints) { this.dataPoints = dataPoints; }

    /**
     * Inner class representing a single data point on the chart.
     */
    public static class DataPoint {
        private String timestamp;
        private double price;

        public DataPoint() {}
        public DataPoint(String timestamp, double price) {
            this.timestamp = timestamp;
            this.price = price;
        }

        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

        public double getPrice() { return price; }
        public void setPrice(double price) { this.price = price; }
    }
}
