package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.Category;
import com.pppr.stock_trading_app.model.ExpertRating;
import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.model.StockRecommendation;
import com.pppr.stock_trading_app.repository.ExpertRatingRepository;
import com.pppr.stock_trading_app.service.AuthenticationService;
import com.pppr.stock_trading_app.service.RecommendationEngineService;
import com.pppr.stock_trading_app.service.RecommendationProvider;
import com.pppr.stock_trading_app.service.StockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import com.pppr.stock_trading_app.model.StockRecommendation;
import com.pppr.stock_trading_app.service.RecommendationProvider;

@RestController
@RequestMapping("/api/stocks")
public class StockController {

    @Autowired
    private StockService stockService;

    /**
     * Inject via the interface so the @Primary RecommendationCacheProxy is used
     * automatically — recommendations are cached for 10 minutes per stock/user pair.
     */
    @Autowired
    private RecommendationProvider recommendationProvider;

    /**
     * Keep a direct reference to the engine for the bulk /recommendations endpoint
     * where we already have a fully-loaded Stock object and want to skip the
     * extra DB/API lookup that getRecommendation(String, userId) would trigger.
     */
    @Autowired
    private RecommendationEngineService recommendationEngineService;

    @Autowired
    private AuthenticationService authService;

    @Autowired
    private ExpertRatingRepository expertRatingRepository;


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
     * Stock recommendations - Returns recommendations for all seeded stocks.
     * Uses the bulk engine method: user context fetched once, expert ratings in
     * one IN query, stocks scored in parallel. Net DB cost: 2 queries (was ~250).
     */
    @GetMapping("/recommendations")
    public ResponseEntity<?> getRecommendations(
            @RequestHeader(value = "Authorization", required = false) String token) {
        String userId = token != null ? authService.validateToken(token) : null;
        List<StockRecommendation> recommendations = recommendationEngineService.getCachedRecommendations(userId);
        return ResponseEntity.ok(recommendations);
    }

    /**
     * Get recommendation for a specific stock.
     * Routed through the caching proxy — repeated calls within 10 min are free.
     */
    @GetMapping("/{symbol}/recommendation")
    public ResponseEntity<?> getSingleRecommendation(
            @PathVariable String symbol,
            @RequestHeader(value = "Authorization", required = false) String token) {

        String userId = token != null ? authService.validateToken(token) : null;
        StockRecommendation rec = recommendationProvider.getRecommendation(symbol, userId);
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

        List<ExpertRating> ratings = expertRatingRepository.findByStock_Id(stock.getId());

        Map<String, Object> response = new HashMap<>();
        response.put("stock", stock);
        response.put("expertRatings", ratings != null ? ratings : new ArrayList<>());

        return ResponseEntity.ok(response);
    }
}
