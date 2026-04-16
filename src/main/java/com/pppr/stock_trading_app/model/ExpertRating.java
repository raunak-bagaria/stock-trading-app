package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "expert_ratings")
public class ExpertRating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rating_id", unique = true)
    private String ratingId;

    private String rating; // e.g., "Strong Buy", "Hold", "Sell"

    @Column(name = "target_price")
    private Double targetPrice;

    @Column(name = "timestamp")
    private LocalDateTime timestamp;

    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private Expert analyst;

    @ManyToOne
    @JoinColumn(name = "stock_id")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Stock stock;

    public ExpertRating() {
        this.ratingId = UUID.randomUUID().toString();
        this.timestamp = LocalDateTime.now();
    }

    // --- Methods from class diagram ---
    public String getRating() { return rating; }

    public String getRecommendation() {
        return "Recommendation: " + this.rating + " with target ₹" + this.targetPrice;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRatingId() { return ratingId; }
    public void setRatingId(String ratingId) { this.ratingId = ratingId; }

    public void setRating(String rating) { this.rating = rating; }

    public Double getTargetPrice() { return targetPrice; }
    public void setTargetPrice(Double targetPrice) { this.targetPrice = targetPrice; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public Expert getAnalyst() { return analyst; }
    public void setAnalyst(Expert analyst) { this.analyst = analyst; }

    public Stock getStock() { return stock; }
    public void setStock(Stock stock) { this.stock = stock; }
}
