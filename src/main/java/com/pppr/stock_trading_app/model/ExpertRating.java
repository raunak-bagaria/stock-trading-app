package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "expert_ratings")
public class ExpertRating {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String ratingId;

    private String rating;        // e.g., "Strong Buy", "Hold"
    private double targetPrice;
    private LocalDateTime timestamp;

    // "analystName" in your diagram refers to the Expert who wrote it
    @ManyToOne
    @JoinColumn(name = "user_id")
    private Expert analyst;

    // "stockId" in your diagram is handled via this relationship
    @ManyToOne
    @JoinColumn(name = "stock_id")
    private Stock stock;

    public ExpertRating() {
        this.timestamp = LocalDateTime.now();
    }

    // Methods from your diagram
    public String getRecommendation() {
        // Logic to return a summary based on rating and target price
        return "Recommendation: " + this.rating + " with a target of " + this.targetPrice;
    }

    // Getters and Setters
    public String getRatingId() { return ratingId; }
    public void setRatingId(String ratingId) { this.ratingId = ratingId; }

    public String getRating() { return rating; }
    public void setRating(String rating) { this.rating = rating; }

    public double getTargetPrice() { return targetPrice; }
    public void setTargetPrice(double targetPrice) { this.targetPrice = targetPrice; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public Expert getAnalyst() { return analyst; }
    public void setAnalyst(Expert analyst) { this.analyst = analyst; }

    public Stock getStock() { return stock; }
    public void setStock(Stock stock) { this.stock = stock; }
}
