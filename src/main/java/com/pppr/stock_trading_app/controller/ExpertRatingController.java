package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.Expert;
import com.pppr.stock_trading_app.model.ExpertRating;
import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.model.User;
import com.pppr.stock_trading_app.repository.ExpertRatingRepository;
import com.pppr.stock_trading_app.service.AuthenticationService;
import com.pppr.stock_trading_app.service.StockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/expert-ratings")
public class ExpertRatingController {

    @Autowired
    private ExpertRatingRepository expertRatingRepository;
    
    @Autowired
    private AuthenticationService authService;
    
    @Autowired
    private StockService stockService;

    @PostMapping
    public ResponseEntity<?> submitRating(
            @RequestHeader("Authorization") String token,
            @RequestBody ExpertRating requestData) {
            
        User user = authService.getUserFromToken(token);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }
        
        if (!(user instanceof Expert)) {
            return ResponseEntity.status(403).body(Map.of("error", "Forbidden: Only Experts can submit ratings."));
        }
        
        Expert expert = (Expert) user;
        if (requestData.getStock() == null || requestData.getStock().getSymbol() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Stock symbol is required"));
        }

        Optional<Stock> stockOpt = stockService.getStockBySymbol(requestData.getStock().getSymbol());
        if (stockOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid stock symbol"));
        }
        
        ExpertRating rating = new ExpertRating();
        rating.setAnalyst(expert);
        rating.setStock(stockOpt.get());
        rating.setRating(requestData.getRating());
        rating.setTargetPrice(requestData.getTargetPrice());
        rating.setTimestamp(LocalDateTime.now());
        
        expertRatingRepository.save(rating);
        
        return ResponseEntity.ok(Map.of("message", "Rating submitted successfully"));
    }
}
