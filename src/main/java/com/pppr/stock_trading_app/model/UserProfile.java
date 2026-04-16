package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "profile_id", unique = true)
    private String profileId;

    @Column(name = "full_name")
    private String fullName;

    private String address;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "profile_picture")
    private String profilePicture;

    @Column(name = "investment_goals")
    private String investmentGoals;

    @Column(name = "risk_profile")
    private String riskProfile;

    @OneToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private Investor investor;

    public UserProfile() {
        this.profileId = UUID.randomUUID().toString();
    }

    // --- Methods from class diagram ---
    public void updateProfile() {
        // Delegated to UserProfileService
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getProfileId() { return profileId; }
    public void setProfileId(String profileId) { this.profileId = profileId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getProfilePicture() { return profilePicture; }
    public void setProfilePicture(String profilePicture) { this.profilePicture = profilePicture; }

    public String getInvestmentGoals() { return investmentGoals; }
    public void setInvestmentGoals(String investmentGoals) { this.investmentGoals = investmentGoals; }

    public String getRiskProfile() { return riskProfile; }
    public void setRiskProfile(String riskProfile) { this.riskProfile = riskProfile; }

    public Investor getInvestor() { return investor; }
    public void setInvestor(Investor investor) { this.investor = investor; }
}