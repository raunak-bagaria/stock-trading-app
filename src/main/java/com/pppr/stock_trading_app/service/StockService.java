package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.model.Category;
import com.pppr.stock_trading_app.model.StockRecommendation;
import com.pppr.stock_trading_app.service.StockService;
import com.pppr.stock_trading_app.facade.StockFacade;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stocks")
public class StockController {

    @Autowired
    private StockService stockService;

    @Autowired
    private StockFacade stockFacade; // The new "Project Manager"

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

    @GetMapping("/search")
    public List<Stock> searchStocks(@RequestParam String q) {
        return stockService.searchStocks(q);
    }

    @GetMapping("/recommendations")
    public ResponseEntity<?> getRecommendations(
            @RequestHeader(value = "Authorization", required = false) String token) {
        return ResponseEntity.ok(stockFacade.getBulkRecommendations(token));
    }

    @GetMapping("/{symbol}/recommendation")
    public ResponseEntity<?> getSingleRecommendation(
            @PathVariable String symbol,
            @RequestHeader(value = "Authorization", required = false) String token) {
        
        StockRecommendation rec = stockFacade.getSingleRecommendation(symbol, token);
        if (rec == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Could not generate recommendation"));
        }
        return ResponseEntity.ok(rec);
    }

    @GetMapping("/{symbol}/details")
    public ResponseEntity<?> getStockDetails(@PathVariable String symbol) {
        Map<String, Object> details = stockFacade.getStockDetailPackage(symbol);
        if (details == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Could not fetch details"));
        }
        return ResponseEntity.ok(details);
    }
    
    // Remaining simple pass-throughs...
    @GetMapping("/categories")
    public List<Category> getCategories() {
        return stockService.getAllCategories();
    }
}