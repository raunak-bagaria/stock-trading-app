package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "experts")
public class Expert extends User {

    private String industryFocus; // e.g., "Technology", "Energy"
    //private Double accuracyScore; // How often their ratings are correct
    private String credentials;   // e.g., "CFA", "MBA Finance"

    // One expert can give many stock ratings
    @OneToMany(mappedBy = "analyst", cascade = CascadeType.ALL)
    private List<ExpertRating> ratingsProvided;

    public Expert() {
        super();
    }

    // Getters and Setters
    public String getIndustryFocus() { return industryFocus; }
    public void setIndustryFocus(String industryFocus) { this.industryFocus = industryFocus; }

    //public Double getAccuracyScore() { return accuracyScore; }
    //public void setAccuracyScore(Double accuracyScore) { this.accuracyScore = accuracyScore; }

    public String getCredentials() { return credentials; }
    public void setCredentials(String credentials) { this.credentials = credentials; }

    public List<ExpertRating> getRatingsProvided() { return ratingsProvided; }
    public void setRatingsProvided(List<ExpertRating> ratingsProvided) { this.ratingsProvided = ratingsProvided; }
}
