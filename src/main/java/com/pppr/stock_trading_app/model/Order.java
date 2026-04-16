package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", unique = true)
    private String orderId;

    @Column(name = "order_type")
    private String orderType; // BUY or SELL

    private Integer quantity;

    private Double price;

    private String status; // PENDING, COMPLETED, CANCELLED

    @Column(name = "timestamp")
    private LocalDateTime timestamp;

    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private Investor investor;

    @ManyToOne
    @JoinColumn(name = "stock_id")
    private Stock stock;

    public Order() {
        this.orderId = UUID.randomUUID().toString();
        this.timestamp = LocalDateTime.now();
    }

    // --- Methods from class diagram ---
    public boolean placeOrder() {
        if (this.quantity == null || this.quantity <= 0 || this.price == null || this.price < 0) {
            return false;
        }
        this.status = "PENDING";
        this.timestamp = LocalDateTime.now();
        return true;
    }

    public boolean cancelOrder() {
        if ("PENDING".equalsIgnoreCase(this.status)) {
            this.status = "CANCELLED";
            return true;
        }
        return false;
    }

    public boolean modifyOrder(int newQuantity, double newPrice) {
        if ("PENDING".equalsIgnoreCase(this.status)) {
            this.quantity = newQuantity;
            this.price = newPrice;
            return true;
        }
        return false;
    }

    public String getOrderStatus() {
        return this.status;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getOrderType() { return orderType; }
    public void setOrderType(String orderType) { this.orderType = orderType; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public Double getPrice() { return price; }
    public void setPrice(Double price) { this.price = price; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public Investor getInvestor() { return investor; }
    public void setInvestor(Investor investor) { this.investor = investor; }

    public Stock getStock() { return stock; }
    public void setStock(Stock stock) { this.stock = stock; }

    public static class Builder {
        private final Order order;

        public Builder() {
            this.order = new Order();
        }

        public Builder investor(Investor investor) {
            this.order.setInvestor(investor);
            return this;
        }

        public Builder stock(Stock stock) {
            this.order.setStock(stock);
            return this;
        }

        public Builder orderType(String orderType) {
            this.order.setOrderType(orderType);
            return this;
        }

        public Builder quantity(Integer quantity) {
            this.order.setQuantity(quantity);
            return this;
        }

        public Builder price(Double price) {
            this.order.setPrice(price);
            return this;
        }

        public Builder status(String status) {
            this.order.setStatus(status);
            return this;
        }

        public Builder timestamp(LocalDateTime timestamp) {
            this.order.setTimestamp(timestamp);
            return this;
        }

        public Order build() {
            return this.order;
        }
    }
}