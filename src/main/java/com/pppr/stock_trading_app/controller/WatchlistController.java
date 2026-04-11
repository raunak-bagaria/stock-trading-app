package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.Watchlist;
import com.pppr.stock_trading_app.service.AuthenticationService;
import com.pppr.stock_trading_app.service.WatchlistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/watchlists")
public class WatchlistController {

    @Autowired
    private WatchlistService watchlistService;

    @Autowired
    private AuthenticationService authService;

    @GetMapping
    public ResponseEntity<?> getWatchlists(@RequestHeader("Authorization") String token) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(watchlistService.getWatchlistsByUser(userId));
    }

    @PostMapping
    public ResponseEntity<?> createWatchlist(
            @RequestHeader("Authorization") String token,
            @RequestBody Map<String, String> request) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        Watchlist wl = watchlistService.createWatchlist(userId, request.get("name"));
        return ResponseEntity.ok(wl);
    }

    @PostMapping("/{watchlistId}/stocks")
    public ResponseEntity<?> addStock(
            @RequestHeader("Authorization") String token,
            @PathVariable String watchlistId,
            @RequestBody Map<String, String> request) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        Watchlist wl = watchlistService.addStockToWatchlist(watchlistId, request.get("symbol"));
        return ResponseEntity.ok(wl);
    }

    @DeleteMapping("/{watchlistId}/stocks/{symbol}")
    public ResponseEntity<?> removeStock(
            @RequestHeader("Authorization") String token,
            @PathVariable String watchlistId,
            @PathVariable String symbol) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        Watchlist wl = watchlistService.removeStockFromWatchlist(watchlistId, symbol);
        return ResponseEntity.ok(wl);
    }

    @DeleteMapping("/{watchlistId}")
    public ResponseEntity<?> deleteWatchlist(
            @RequestHeader("Authorization") String token,
            @PathVariable String watchlistId) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        watchlistService.deleteWatchlist(watchlistId);
        return ResponseEntity.ok(Map.of("message", "Watchlist deleted"));
    }
}
