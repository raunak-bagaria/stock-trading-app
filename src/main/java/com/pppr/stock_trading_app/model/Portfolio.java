package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "portfolios")
public class Portfolio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "portfolio_id", unique = true)
    private String portfolioId;

    @Column(name = "total_value")
    private Double totalValue = 0.0;

    @Column(name = "invested_value")
    private Double investedValue = 0.0;

    @Column(name = "total_returns")
    private Double totalReturns = 0.0;

    @Column(name = "return_percentage")
    private Double returnPercentage = 0.0;

    @Column(name = "realized_pnl")
    private Double realizedPnl = 0.0;

    @OneToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private Investor investor;

    public Portfolio() {
        this.portfolioId = UUID.randomUUID().toString();
    }

    // --- Methods from class diagram ---
    public double calculateTotalValue() {
        // Recalculate based on current stock prices
        return this.totalValue != null ? this.totalValue : 0.0;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPortfolioId() { return portfolioId; }
    public void setPortfolioId(String portfolioId) { this.portfolioId = portfolioId; }

    public Double getTotalValue() { return totalValue; }
    public void setTotalValue(Double totalValue) { this.totalValue = totalValue; }

    public Double getInvestedValue() { return investedValue; }
    public void setInvestedValue(Double investedValue) { this.investedValue = investedValue; }

    public Double getTotalReturns() { return totalReturns; }
    public void setTotalReturns(Double totalReturns) { this.totalReturns = totalReturns; }

    public Double getReturnPercentage() { return returnPercentage; }
    public void setReturnPercentage(Double returnPercentage) { this.returnPercentage = returnPercentage; }

    public Double getRealizedPnl() { return realizedPnl; }
    public void setRealizedPnl(Double realizedPnl) { this.realizedPnl = realizedPnl; }

    public Investor getInvestor() { return investor; }
    public void setInvestor(Investor investor) { this.investor = investor; }
}
