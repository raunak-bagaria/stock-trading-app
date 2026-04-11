package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.Settings;
import com.pppr.stock_trading_app.repository.SettingsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SettingsService {

    @Autowired
    private SettingsRepository settingsRepository;

    public Optional<Settings> getSettings(String userId) {
        return settingsRepository.findByInvestor_UserId(userId);
    }

    public Settings updateSettings(String userId, Settings updated) {
        Settings settings = settingsRepository.findByInvestor_UserId(userId)
                .orElseThrow(() -> new RuntimeException("Settings not found"));

        if (updated.getTheme() != null) settings.setTheme(updated.getTheme());
        if (updated.getNotifications() != null) settings.setNotifications(updated.getNotifications());
        if (updated.getLanguage() != null) settings.setLanguage(updated.getLanguage());
        if (updated.getCurrency() != null) settings.setCurrency(updated.getCurrency());

        return settingsRepository.save(settings);
    }

    public Settings changeTheme(String userId, String theme) {
        Settings settings = settingsRepository.findByInvestor_UserId(userId)
                .orElseThrow(() -> new RuntimeException("Settings not found"));
        settings.changeTheme(theme);
        return settingsRepository.save(settings);
    }

    public Settings toggleNotifications(String userId) {
        Settings settings = settingsRepository.findByInvestor_UserId(userId)
                .orElseThrow(() -> new RuntimeException("Settings not found"));
        settings.toggleNotifications();
        return settingsRepository.save(settings);
    }
}
