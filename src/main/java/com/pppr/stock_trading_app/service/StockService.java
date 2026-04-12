package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.model.Category;
import com.pppr.stock_trading_app.model.Fundamentals;
import com.pppr.stock_trading_app.repository.StockRepository;
import com.pppr.stock_trading_app.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;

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

    private final ExecutorService crawlerExecutor = Executors.newSingleThreadExecutor();

    public List<Stock> getAllStocks() {
        return stockRepository.findAll();
    }

    private List<Stock> cachedLiveStocks = null;
    private long lastCacheTime = 0;

    @SuppressWarnings("unchecked")
    public List<Stock> getAllStocksWithLiveDetails() {
        return stockRepository.findAll();
    }

    @Async
    public void startHeartbeat() {
        System.out.println("🚀 [Heartbeat] Started perpetual price cycle...");
        while (true) {
            List<Stock> stocks = stockRepository.findAll();
            for (Stock stock : stocks) {
                try {
                    Map<String, Object> data = stockDataAPIService.fetchQuote(stock.getSymbol());
                    if (data != null && "success".equals(data.get("status"))) {
                        double price = toDouble(data.get("last_price"));
                        double prevClose = toDouble(data.get("previous_close"));
                        long vol = toLong(data.get("volume"));
                        
                        if (price > 0 && !Double.isNaN(price)) stock.setCurrentPrice(price);
                        if (prevClose > 0 && !Double.isNaN(prevClose)) stock.setPreviousClose(prevClose);
                        if (vol > 0) stock.setVolume(vol);
                        
                        stockRepository.save(stock); // Refresh Price/Vol
                        System.out.println("✅ [Heartbeat] Live Price Update: " + stock.getSymbol() + " -> $" + stock.getCurrentPrice());
                    }

                    // SAFETY DELAY: 15.0 seconds MANDATORY (even if failed/blocked)
                    Thread.sleep(15000); 
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (Exception e) {
                    System.err.println("❌ Heartbeat skip for " + stock.getSymbol() + ": " + e.getMessage());
                    try { Thread.sleep(15000); } catch (Exception ignored) {} // Still sleep on unexpected error
                }
            }
            System.out.println("🏁 [Heartbeat] Cycle complete. Restarting...");
        }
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

        String name = (String) data.get("company_name");
        if (name != null && !name.trim().isEmpty()) stock.setName(name);

        double currPrice = toDouble(data.get("last_price"));
        if (currPrice > 0 && !Double.isNaN(currPrice)) stock.setCurrentPrice(currPrice);

        double prevClose = toDouble(data.get("previous_close"));
        if (prevClose > 0 && !Double.isNaN(prevClose)) stock.setPreviousClose(prevClose);

        long vol = toLong(data.get("volume"));
        if (vol > 0) stock.setVolume(vol);

        double mktCap = toDouble(data.get("market_cap"));
        if (mktCap != 0 && !Double.isNaN(mktCap)) stock.setMarketCap(mktCap);

        double pe = toDouble(data.get("pe_ratio"));
        if (pe != 0 && !Double.isNaN(pe)) stock.setPeRatio(pe);

        double eps = toDouble(data.get("earnings_per_share"));
        if (eps != 0 && !Double.isNaN(eps)) stock.setEps(eps);

        double bv = toDouble(data.get("book_value"));
        if (bv != 0 && !Double.isNaN(bv)) stock.setBookValue(bv);

        double dy = toDouble(data.get("dividend_yield"));
        if (dy != 0 && !Double.isNaN(dy)) stock.setDividendYield(dy);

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
