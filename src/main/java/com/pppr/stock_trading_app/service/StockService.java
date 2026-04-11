package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.model.Category;
import com.pppr.stock_trading_app.repository.StockRepository;
import com.pppr.stock_trading_app.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Single Responsibility: handles all stock-related business logic.
 */
@Service
public class StockService {

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private StockDataAPIService stockDataAPIService;

    public List<Stock> getAllStocks() {
        return stockRepository.findAll();
    }

    public Optional<Stock> getStockById(Long id) {
        return stockRepository.findById(id);
    }

    public Optional<Stock> getStockBySymbol(String symbol) {
        return stockRepository.findBySymbol(symbol);
    }

    public List<Stock> searchStocks(String query) {
        return stockRepository.findByNameContainingIgnoreCaseOrSymbolContainingIgnoreCase(query, query);
    }

    public List<Stock> getStocksByCategory(Long categoryId) {
        return stockRepository.findByCategory_Id(categoryId);
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    /**
     * Fetch live stock data from external API and enrich the Stock entity.
     */
    @SuppressWarnings("unchecked")
    public Stock getStockDetailsFromAPI(String symbol) {
        Map<String, Object> apiResponse = stockDataAPIService.fetchStockData(symbol);
        if (!"success".equals(apiResponse.get("status"))) {
            return null;
        }

        Map<String, Object> data = (Map<String, Object>) apiResponse.get("data");
        if (data == null) return null;

        // Find or create stock in DB
        Stock stock = stockRepository.findBySymbol(symbol)
                .orElseGet(() -> {
                    Stock s = new Stock();
                    s.setSymbol(symbol);
                    return s;
                });

        stock.setName((String) data.get("company_name"));
        stock.setCurrentPrice(toDouble(data.get("last_price")));
        stock.setPreviousClose(toDouble(data.get("previous_close")));
        stock.setVolume(toLong(data.get("volume")));
        stock.setMarketCap(toDouble(data.get("market_cap")));

        stockRepository.save(stock);

        // Enrich with transient DTOs
        String exchange = (String) apiResponse.get("exchange");
        stock.setFundamentals(stockDataAPIService.buildFundamentals(data));
        stock.setExchangeData(stockDataAPIService.buildExchangeData(data, exchange != null ? exchange : "NSE"));

        return stock;
    }

    /**
     * Search stocks from external API.
     */
    public Map<String, Object> searchStocksFromAPI(String query) {
        return stockDataAPIService.searchStocks(query);
    }

    public Stock saveStock(Stock stock) {
        return stockRepository.save(stock);
    }

    private double toDouble(Object val) {
        if (val == null) return 0.0;
        if (val instanceof Number) return ((Number) val).doubleValue();
        try { return Double.parseDouble(val.toString()); } catch (Exception e) { return 0.0; }
    }

    private long toLong(Object val) {
        if (val == null) return 0L;
        if (val instanceof Number) return ((Number) val).longValue();
        try { return Long.parseLong(val.toString()); } catch (Exception e) { return 0L; }
    }
}
