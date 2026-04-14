package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.model.Category;
import com.pppr.stock_trading_app.service.StockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import com.pppr.stock_trading_app.model.StockRecommendation;
import com.pppr.stock_trading_app.service.RecommendationEngineService;

@RestController
@RequestMapping("/api/stocks")
public class StockController {

    @Autowired
    private StockService stockService;

    @Autowired
    private RecommendationEngineService recommendationEngineService;

    @Autowired
    private com.pppr.stock_trading_app.service.AuthenticationService authService;

    @Autowired
    private com.pppr.stock_trading_app.repository.ExpertRatingRepository expertRatingRepository;

    @GetMapping
    public List<Stock> getAllStocks() {
        return stockService.getAllStocks();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getStock(@PathVariable Long id) {
        return stockService.getStockById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/symbol/{symbol}")
    public ResponseEntity<?> getStockBySymbol(@PathVariable String symbol) {
        return stockService.getStockBySymbol(symbol)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public List<Stock> searchStocks(@RequestParam String q) {
        return stockService.searchStocks(q);
    }

    @GetMapping("/search/api")
    public Map<String, Object> searchStocksFromAPI(@RequestParam String q) {
        return stockService.searchStocksFromAPI(q);
    }

    @GetMapping("/live/{symbol}")
    public ResponseEntity<?> getLiveStockData(@PathVariable String symbol) {
        Stock stock = stockService.getStockDetailsFromAPI(symbol);
        if (stock == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Could not fetch data for " + symbol));
        }
        return ResponseEntity.ok(stock);
    }

    @GetMapping("/categories")
    public List<Category> getCategories() {
        return stockService.getAllCategories();
    }

    @GetMapping("/category/{categoryId}")
    public List<Stock> getStocksByCategory(@PathVariable Long categoryId) {
        return stockService.getStocksByCategory(categoryId);
    }

    /**
     * Stock recommendations - Returns recommendations for seeded stocks
     */
    @GetMapping("/recommendations")
    public ResponseEntity<?> getRecommendations(@RequestHeader(value = "Authorization", required = false) String token) {
        String userId = token != null ? authService.validateToken(token) : null;
        List<Stock> stocks = stockService.getAllStocksWithLiveDetails();
        List<StockRecommendation> recommendations = new ArrayList<>();
        
        for (Stock stock : stocks) {
            StockRecommendation rec = recommendationEngineService.getRecommendation(stock, userId);
            if (rec != null) {
                recommendations.add(rec);
            }
        }
        
        return ResponseEntity.ok(recommendations);
    }

    /**
     * Get recommendation for a specific stock
     */
    @GetMapping("/{symbol}/recommendation")
    public ResponseEntity<?> getSingleRecommendation(
            @PathVariable String symbol, 
            @RequestHeader(value = "Authorization", required = false) String token) {
        
        String userId = token != null ? authService.validateToken(token) : null;
        Stock stock = stockService.getStockDetailsFromAPI(symbol);
        StockRecommendation rec = recommendationEngineService.getRecommendation(stock, userId);
        if (rec == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Could not generate recommendation for " + symbol));
        }
        return ResponseEntity.ok(rec);
    }
    /**
     * Get detailed stock info including fundamentals, exchange data, and expert ratings.
     */
    @GetMapping("/{symbol}/details")
    public ResponseEntity<?> getStockDetails(@PathVariable String symbol) {
        Stock stock = stockService.getStockDetailsFromAPI(symbol);
        if (stock == null || stock.getId() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Could not fetch details for " + symbol));
        }
        
        java.util.List<com.pppr.stock_trading_app.model.ExpertRating> ratings = 
            expertRatingRepository.findByStock_Id(stock.getId());
            
        Map<String, Object> response = new java.util.HashMap<>();
        response.put("stock", stock);
        response.put("expertRatings", ratings != null ? ratings : new java.util.ArrayList<>());
        
        return ResponseEntity.ok(response);
    }
}
