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

    @Column(name = "market_cap")
    private Double marketCap;

    @Column(name = "pe_ratio")
    private Double peRatio;

    private Double eps;

    @Column(name = "book_value")
    private Double bookValue;

    @Column(name = "dividend_yield")
    private Double dividendYield;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    // Transient fields populated from StockDataAPIService (not persisted)
    @Transient
    private PriceChart priceChart;

    @Transient
    private Fundamentals fundamentals;

    @Transient
    private ExchangeData exchangeData;

    @OneToMany(mappedBy = "stock", cascade = CascadeType.ALL)
    @JsonIgnore
    private List<ExpertRating> expertRatings;

    public Stock() {
        this.stockId = UUID.randomUUID().toString();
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

    public Double getMarketCap() { return marketCap; }
    public void setMarketCap(Double marketCap) { this.marketCap = marketCap; }

    public Double getPeRatio() { return peRatio; }
    public void setPeRatio(Double peRatio) { this.peRatio = peRatio; }

    public Double getEps() { return eps; }
    public void setEps(Double eps) { this.eps = eps; }

    public Double getBookValue() { return bookValue; }
    public void setBookValue(Double bookValue) { this.bookValue = bookValue; }

    public Double getDividendYield() { return dividendYield; }
    public void setDividendYield(Double dividendYield) { this.dividendYield = dividendYield; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }

    public void setPriceChart(PriceChart priceChart) { this.priceChart = priceChart; }
    public void setFundamentals(Fundamentals fundamentals) { this.fundamentals = fundamentals; }
    public void setExchangeData(ExchangeData exchangeData) { this.exchangeData = exchangeData; }

    public List<ExpertRating> getExpertRatings() { return expertRatings; }
    public void setExpertRatings(List<ExpertRating> expertRatings) { this.expertRatings = expertRatings; }
}