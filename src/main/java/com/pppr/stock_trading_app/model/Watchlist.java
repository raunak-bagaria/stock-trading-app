package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "watchlists")
public class Watchlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "watchlist_id", unique = true)
    private String watchlistId;

    private String name;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private Investor investor;

    @ManyToMany
    @JoinTable(
        name = "watchlist_stocks",
        joinColumns = @JoinColumn(name = "watchlist_id", referencedColumnName = "id"),
        inverseJoinColumns = @JoinColumn(name = "stock_id", referencedColumnName = "id")
    )
    private List<Stock> stocks;

    public Watchlist() {
        this.watchlistId = UUID.randomUUID().toString();
        this.createdAt = LocalDateTime.now();
    }

    // --- Methods from class diagram ---
    public void addStock(Stock stock) {
        this.stocks.add(stock);
    }

    public void removeStock(Stock stock) {
        this.stocks.remove(stock);
    }

    public List<Stock> getStocks() {
        return this.stocks;
    }

    public void updateWatchlist() {
        // Delegated to WatchlistService
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getWatchlistId() { return watchlistId; }
    public void setWatchlistId(String watchlistId) { this.watchlistId = watchlistId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Investor getInvestor() { return investor; }
    public void setInvestor(Investor investor) { this.investor = investor; }

    public void setStocks(List<Stock> stocks) { this.stocks = stocks; }
}
