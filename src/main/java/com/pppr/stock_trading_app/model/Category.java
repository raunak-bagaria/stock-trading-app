package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_id", unique = true)
    private String categoryId;

    @Column(nullable = false)
    private String name;

    private String description;

    private String type;

    @OneToMany(mappedBy = "category")
    @JsonIgnore
    private List<Stock> stocks;

    public Category() {
        this.categoryId = UUID.randomUUID().toString();
    }

    // --- Methods from class diagram ---
    @JsonIgnore
    public List<Stock> getStocksByCategory() {
        return this.stocks;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public List<Stock> getStocks() { return stocks; }
    public void setStocks(List<Stock> stocks) { this.stocks = stocks; }
}
