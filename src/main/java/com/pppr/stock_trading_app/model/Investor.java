package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "investors")
@DiscriminatorValue("INVESTOR")
public class Investor extends User {

    @Column(name = "kyc_status")
    private Boolean kycStatus = false;

    @Column(name = "portfolio_id")
    private String portfolioId;

    @Column(name = "bank_details")
    private String bankDetails;

    // Relationships from class diagram
    @OneToOne(mappedBy = "investor", cascade = CascadeType.ALL)
    private UserProfile userProfile;

    @OneToOne(mappedBy = "investor", cascade = CascadeType.ALL)
    private Settings settings;

    @OneToOne(mappedBy = "investor", cascade = CascadeType.ALL)
    private Portfolio portfolio;

    @OneToMany(mappedBy = "investor", cascade = CascadeType.ALL)
    private List<Watchlist> watchlists;

    @OneToMany(mappedBy = "investor", cascade = CascadeType.ALL)
    private List<Order> orders;

    @OneToMany(mappedBy = "investor", cascade = CascadeType.ALL)
    private List<Payment> payments;

    public Investor() {
        super();
    }

    // --- Methods from class diagram ---
    public boolean acceptTnC() {
        this.kycStatus = true;
        return true;
    }

    public void setPersonalizedInterests() {
        // Delegated to UserProfileService
    }

    // Getters and Setters
    public Boolean getKycStatus() { return kycStatus; }
    public void setKycStatus(Boolean kycStatus) { this.kycStatus = kycStatus; }

    public String getPortfolioId() { return portfolioId; }
    public void setPortfolioId(String portfolioId) { this.portfolioId = portfolioId; }

    public String getBankDetails() { return bankDetails; }
    public void setBankDetails(String bankDetails) { this.bankDetails = bankDetails; }

    public UserProfile getUserProfile() { return userProfile; }
    public void setUserProfile(UserProfile userProfile) { this.userProfile = userProfile; }

    public Settings getSettings() { return settings; }
    public void setSettings(Settings settings) { this.settings = settings; }

    public Portfolio getPortfolio() { return portfolio; }
    public void setPortfolio(Portfolio portfolio) { this.portfolio = portfolio; }

    public List<Watchlist> getWatchlists() { return watchlists; }
    public void setWatchlists(List<Watchlist> watchlists) { this.watchlists = watchlists; }

    public List<Order> getOrders() { return orders; }
    public void setOrders(List<Order> orders) { this.orders = orders; }

    public List<Payment> getPayments() { return payments; }
    public void setPayments(List<Payment> payments) { this.payments = payments; }
}