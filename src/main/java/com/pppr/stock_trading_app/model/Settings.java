package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "settings")
public class Settings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "settings_id", unique = true)
    private String settingsId;

    @Column(name = "theme")
    private String theme = "dark";

    private Boolean notifications = true;

    private String language = "en";

    private String currency = "INR";

    @OneToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private Investor investor;

    public Settings() {
        this.settingsId = UUID.randomUUID().toString();
    }

    // --- Methods from class diagram ---
    public void updateSettings() {
        // Delegated to SettingsService
    }

    public void changeTheme(String theme) {
        this.theme = theme;
    }

    public void toggleNotifications() {
        this.notifications = !this.notifications;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSettingsId() { return settingsId; }
    public void setSettingsId(String settingsId) { this.settingsId = settingsId; }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }

    public Boolean getNotifications() { return notifications; }
    public void setNotifications(Boolean notifications) { this.notifications = notifications; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public Investor getInvestor() { return investor; }
    public void setInvestor(Investor investor) { this.investor = investor; }
}
