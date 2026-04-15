package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Entity
@Table(name = "market_indices")
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
public class MarketIndex {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "index_id", unique = true)
    private String indexId;

    @Column(name = "index_name")
    private String indexName;

    @Column(name = "current_value")
    private Double currentValue;

    private Double change;

    @Column(name = "change_percentage")
    private Double changePercentage;

    @Column(name = "timestamp")
    private LocalDateTime timestamp;

    public MarketIndex() {
        this.indexId = UUID.randomUUID().toString();
        this.timestamp = LocalDateTime.now();
    }

    // --- Methods from class diagram ---
    @JsonIgnore
    public MarketIndex getIndexData() {
        return this;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIndexId() {
        return indexId;
    }

    public void setIndexId(String indexId) {
        this.indexId = indexId;
    }

    public String getIndexName() {
        return indexName;
    }

    public void setIndexName(String indexName) {
        this.indexName = indexName;
    }

    public Double getCurrentValue() {
        return currentValue;
    }

    public void setCurrentValue(Double currentValue) {
        this.currentValue = currentValue;
    }

    public Double getChange() {
        return change;
    }

    public void setChange(Double change) {
        this.change = change;
    }

    public Double getChangePercentage() {
        return changePercentage;
    }

    public void setChangePercentage(Double changePercentage) {
        this.changePercentage = changePercentage;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}