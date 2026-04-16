package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "experts")
@DiscriminatorValue("EXPERT")
public class Expert extends User {

    @Column(name = "industry_focus")
    private String industryFocus;

    private String credentials;

    @OneToMany(mappedBy = "analyst", cascade = CascadeType.ALL)
    private List<ExpertRating> ratingsProvided;

    public Expert() {
        super();
    }

    // Method from class diagram
    public int jobStock() {
        return ratingsProvided != null ? ratingsProvided.size() : 0;
    }

    // Getters and Setters
    public String getIndustryFocus() { return industryFocus; }
    public void setIndustryFocus(String industryFocus) { this.industryFocus = industryFocus; }

    public String getCredentials() { return credentials; }
    public void setCredentials(String credentials) { this.credentials = credentials; }

    public List<ExpertRating> getRatingsProvided() { return ratingsProvided; }
    public void setRatingsProvided(List<ExpertRating> ratingsProvided) { this.ratingsProvided = ratingsProvided; }
}
