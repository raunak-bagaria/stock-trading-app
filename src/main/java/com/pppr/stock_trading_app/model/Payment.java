package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_id", unique = true)
    private String paymentId;

    private Double amount;

    @Column(name = "payment_method")
    private String paymentMethod;

    private String status;

    @Column(name = "timestamp")
    private LocalDateTime timestamp;

    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private Investor investor;

    public Payment() {
        this.paymentId = UUID.randomUUID().toString();
        this.timestamp = LocalDateTime.now();
    }

    // --- Methods from class diagram ---
    public boolean processPayment() {
        // Stub — always succeeds
        this.status = "COMPLETED";
        return true;
    }

    public boolean verifyPayment() {
        return "COMPLETED".equalsIgnoreCase(this.status);
    }

    public boolean refundPayment() {
        if ("COMPLETED".equalsIgnoreCase(this.status)) {
            this.status = "REFUNDED";
            return true;
        }
        return false;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public Investor getInvestor() { return investor; }
    public void setInvestor(Investor investor) { this.investor = investor; }
}
