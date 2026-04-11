package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.Settings;
import com.pppr.stock_trading_app.service.AuthenticationService;
import com.pppr.stock_trading_app.service.SettingsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    @Autowired
    private SettingsService settingsService;

    @Autowired
    private AuthenticationService authService;

    @GetMapping
    public ResponseEntity<?> getSettings(@RequestHeader("Authorization") String token) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return settingsService.getSettings(userId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping
    public ResponseEntity<?> updateSettings(
            @RequestHeader("Authorization") String token,
            @RequestBody Settings settings) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(settingsService.updateSettings(userId, settings));
    }

    @PutMapping("/theme")
    public ResponseEntity<?> changeTheme(
            @RequestHeader("Authorization") String token,
            @RequestBody Map<String, String> request) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(settingsService.changeTheme(userId, request.get("theme")));
    }

    @PutMapping("/notifications")
    public ResponseEntity<?> toggleNotifications(@RequestHeader("Authorization") String token) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(settingsService.toggleNotifications(userId));
    }
}
