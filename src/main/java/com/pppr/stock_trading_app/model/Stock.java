package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "stocks")
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stock_id", unique = true)
    private String stockId;

    @Column(nullable = false)
    private String symbol;

    private String name;

    @Column(name = "current_price")
    private Double currentPrice;

    @Column(name = "previous_close")
    private Double previousClose;

    private Long volume;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    // Transient fields populated from StockDataAPIService (not persisted)
    @Transient
    private PriceChart priceChart;

    @Embedded
    private Fundamentals fundamentals;

    @Transient
    private ExchangeData exchangeData;

    @OneToMany(mappedBy = "stock", cascade = CascadeType.ALL)
    @JsonIgnore
    private List<ExpertRating> expertRatings;

    public Stock() {
        this.stockId = UUID.randomUUID().toString();
        this.fundamentals = new Fundamentals();
    }

    // --- Methods from class diagram ---
    public PriceChart getPriceChart() { return priceChart; }
    public Fundamentals getFundamentals() { return fundamentals; }
    public ExchangeData getExchangeData() { return exchangeData; }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getStockId() { return stockId; }
    public void setStockId(String stockId) { this.stockId = stockId; }

    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Double getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(Double currentPrice) { this.currentPrice = currentPrice; }

    public Double getPreviousClose() { return previousClose; }
    public void setPreviousClose(Double previousClose) { this.previousClose = previousClose; }

    public Long getVolume() { return volume; }
    public void setVolume(Long volume) { this.volume = volume; }

    public Double getMarketCap() { 
        return (fundamentals != null) ? fundamentals.getMarketCap() : null; 
    }
    public void setMarketCap(Double marketCap) { 
        this.fundamentals.setMarketCap(marketCap); 
    }

    public Double getPeRatio() { 
        return (fundamentals != null) ? fundamentals.getPeRatio() : null;
    }
    public void setPeRatio(Double peRatio) { 
        this.fundamentals.setPeRatio(peRatio);
    }

    public Double getEps() {
        return (fundamentals != null) ? fundamentals.getEps() : null;
    }
    public void setEps(Double eps) { 
        this.fundamentals.setEps(eps);
    }

    public Double getBookValue() {
        return (fundamentals != null) ? fundamentals.getBookValue() : null;
    }
    public void setBookValue(Double bookValue) { 
        this.fundamentals.setBookValue(bookvalue); 
    }

    public Double getDividendYield() {
        return (fundamentals != null) ? fundamentals.getDividendYield() : null;
    }
    public void setDividendYield(Double dividendYield) { 
        this.fundamentals.setDividendYield(dividend_yield);
    }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }

    public void setPriceChart(PriceChart priceChart) { this.priceChart = priceChart; }
    public void setFundamentals(Fundamentals fundamentals) { this.fundamentals = fundamentals; }
    public void setExchangeData(ExchangeData exchangeData) { this.exchangeData = exchangeData; }

    public List<ExpertRating> getExpertRatings() { return expertRatings; }
    public void setExpertRatings(List<ExpertRating> expertRatings) { this.expertRatings = expertRatings; }
}