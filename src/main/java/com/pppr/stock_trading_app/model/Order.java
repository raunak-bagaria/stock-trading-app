package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String orderId;              // unique identifier per order

    private String userId;               // ID of the user placing the order
    @Column(name = "stock_symbol", insertable = false, updatable = false)
    private String stockSymbol;
    private String orderType;            // buy or sell?
    private Integer quantity;
    private Double priceAtOrder;
    private String status;               // e.g., PENDING, COMPLETED, CANCELLED
    private LocalDateTime orderTime;

    // internally db only stores join column attribute not full object
    @ManyToOne      // from this entity to other entity therefore many to one
    @JoinColumn(name = "investor_id")
    private Investor investor;

    // since we're unclear on storing this in the db, beware of this annotation and it's handling
    @ManyToOne
    @JoinColumn(name = "stock_symbol")
    private Stock stock;

    public Order() {}

    public Boolean placeOrder() {
        if (this.quantity <= 0 || this.priceAtOrder < 0) {
            return false;
        }
        this.status = "PENDING";
        this.orderTime = LocalDateTime.now();
        return true;
    }

    public Boolean cancelOrder() {
        // rule - cancel only if placed and not completed in the first place
        if ("PENDING".equalsIgnoreCase(this.status)) {
            this.status = "CANCELLED";
            return true;
        }
        return false;
    }

    public Boolean modifyOrder(int newQuantity, double newPrice) {
        if ("PENDING".equalsIgnoreCase(this.status)) {
            this.quantity = newQuantity;
            this.priceAtOrder = newPrice;
            return true;
        }
        return false;
    }

    public String getOrderStatus() {
        return getStatus();
    }

    // Getters and Setters
    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getStockSymbol() { return stockSymbol; }
    public void setStockSymbol(String stockSymbol) { this.stockSymbol = stockSymbol; }

    public String getOrderType() { return orderType; }
    public void setOrderType(String orderType) { this.orderType = orderType; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public Double getPriceAtOrder() { return priceAtOrder; }
    public void setPriceAtOrder(Double priceAtOrder) { this.priceAtOrder = priceAtOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getOrderTime() { return orderTime; }
    public void setOrderTime(LocalDateTime orderTime) { this.orderTime = orderTime; }

    public Investor getInvestor() { return investor; }
    public void setInvestor(Investor investor) { this.investor = investor; }

    public Stock getStock() { return stock; }
    public void setStock(Stock stock) { this.stock = stock; }
}