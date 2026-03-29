package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;

@Entity
@Table(name = "portfolios")
public class Portfolio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double totalValue;
    private Double profitLoss;
    private Double dailyChange;

    @OneToOne
    @JoinColumn(name = "investor_id")
    private Investor investor;

    public Portfolio() {}

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Double getTotalValue() { return totalValue; }
    public void setTotalValue(Double totalValue) { this.totalValue = totalValue; }

    public Double getProfitLoss() { return profitLoss; }
    public void setProfitLoss(Double profitLoss) { this.profitLoss = profitLoss; }

    public Double getDailyChange() { return dailyChange; }
    public void setDailyChange(Double dailyChange) { this.dailyChange = dailyChange; }

    public Investor getInvestor() { return investor; }
    public void setInvestor(Investor investor) { this.investor = investor; }
}
