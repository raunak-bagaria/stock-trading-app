package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.service.AuthenticationService;
import com.pppr.stock_trading_app.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private AuthenticationService authService;

    @GetMapping
    public ResponseEntity<?> getDashboard(@RequestHeader("Authorization") String token) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(dashboardService.getDashboardOverview(userId));
    }
}
