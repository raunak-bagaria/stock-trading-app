package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.Portfolio;
import com.pppr.stock_trading_app.model.Holding;
import com.pppr.stock_trading_app.service.AuthenticationService;
import com.pppr.stock_trading_app.service.PortfolioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/portfolio")
public class PortfolioController {

    @Autowired
    private PortfolioService portfolioService;

    @Autowired
    private AuthenticationService authService;

    @GetMapping
    public ResponseEntity<?> getPortfolio(@RequestHeader("Authorization") String token) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        return portfolioService.getPortfolioByUserId(userId)
                .map(portfolio -> {
                    portfolio = portfolioService.calculatePerformance(portfolio);
                    List<Holding> holdings = portfolioService.getHoldings(portfolio.getId());
                    return ResponseEntity.ok(Map.of("portfolio", portfolio, "holdings", holdings));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
