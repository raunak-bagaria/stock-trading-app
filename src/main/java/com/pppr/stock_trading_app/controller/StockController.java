package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.model.Category;
import com.pppr.stock_trading_app.service.StockService;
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
     * Stock recommendations — STUB (left empty per requirements).
     */
    @GetMapping("/recommendations")
    public ResponseEntity<?> getRecommendations() {
        return ResponseEntity.ok(Map.of(
            "message", "Stock recommendations feature coming soon",
            "recommendations", List.of()
        ));
    }
}
