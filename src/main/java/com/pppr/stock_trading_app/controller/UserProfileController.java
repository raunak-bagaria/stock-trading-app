package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.UserProfile;
import com.pppr.stock_trading_app.service.AuthenticationService;
import com.pppr.stock_trading_app.service.UserProfileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class UserProfileController {

    @Autowired
    private UserProfileService userProfileService;

    @Autowired
    private AuthenticationService authService;

    @GetMapping
    public ResponseEntity<?> getProfile(@RequestHeader("Authorization") String token) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return userProfileService.getProfile(userId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping
    public ResponseEntity<?> updateProfile(
            @RequestHeader("Authorization") String token,
            @RequestBody UserProfile profile) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(userProfileService.updateProfile(userId, profile));
    }
}
