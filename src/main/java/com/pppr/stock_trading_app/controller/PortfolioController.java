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
                    
                    String riskProfile = "Moderate";
                    if (portfolio.getInvestor() != null && portfolio.getInvestor().getUserProfile() != null) {
                        String userRisk = portfolio.getInvestor().getUserProfile().getRiskProfile();
                        if (userRisk != null && !userRisk.isEmpty()) {
                            riskProfile = userRisk;
                        }
                    }
                    
                    Map<String, Object> analysis = portfolioService.getPortfolioAnalysis(portfolio, holdings, riskProfile);
                    
                    return ResponseEntity.ok(Map.of("portfolio", portfolio, "holdings", holdings, "analysis", analysis));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
