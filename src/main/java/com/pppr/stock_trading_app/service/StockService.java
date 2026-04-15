package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.model.Category;
import com.pppr.stock_trading_app.repository.StockRepository;
import com.pppr.stock_trading_app.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Async;
import org.springframework.cache.annotation.Cacheable;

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

    @Value("${app.marketdata.provider:yfinance}")
    private String marketDataProvider;

    @Value("${app.heartbeat.quote-interval-ms:-1}")
    private long configuredQuoteIntervalMs;

    public List<Stock> getAllStocks() {
        return stockRepository.findAllWithCategory();
    }

    @SuppressWarnings("unchecked")
    public List<Stock> getAllStocksWithLiveDetails() {
        return stockRepository.findAllWithCategory();
    }

    private boolean isBlank(Double val) {
        return val == null || val == 0.0 || Double.isNaN(val);
    }

    /**
     * Returns true if the stock is missing any fast-moving price/volume values
     * (i.e., currentPrice, previousClose, or volume are null, 0, or NaN).
     */
    private boolean isMissingPriceData(Stock stock) {
        return isBlank(stock.getCurrentPrice())
            || isBlank(stock.getPreviousClose())
            || (stock.getVolume() == null || stock.getVolume() == 0L);
    }

    /**
     * Background price updater — called by DataInitializer AFTER it has
     * already completed the one-time fundamentals fill pass (OVERVIEW).
     *
     * Step 1 — Price Fill:
     *   Any stock still missing currentPrice / previousClose / volume gets a
     *   GLOBAL_QUOTE call before the round-robin begins.
     *
     * Step 2 — Perpetual Circular Heartbeat:
     *   Infinite round-robin over all stocks issuing GLOBAL_QUOTE calls to
     *   keep prices and volumes fresh. Stock list is refreshed each full lap
     *   so newly added stocks are automatically included.
     *
     * NOTE: Fundamentals (peRatio, eps, marketCap, etc.) are intentionally
     * NOT re-fetched here — DataInitializer owns that one-time pass.
     */
    @Async
    public void startHeartbeat() {
        System.out.println("🚀 [Heartbeat] Started (fundamentals already filled by DataInitializer).");

        // ── PHASE 2: price fill pass, then perpetual circular heartbeat ──
        System.out.println("🔄 [Phase 2] Starting price fill pass before circular heartbeat...");

        // 2a — Price Fill: prioritize stocks with missing/placeholder price data
        try {
            List<Stock> allStocks = stockRepository.findAll();
            int priceFilled = 0;
            for (Stock stock : allStocks) {
                if (!isMissingPriceData(stock)) {
                    System.out.println("⏭️  [Phase 2 Fill] Price data already present for " + stock.getSymbol() + ", skipping.");
                    continue;
                }
                System.out.println("🔍 [Phase 2 Fill] Fetching live price for " + stock.getSymbol() + "…");
                try {
                    Map<String, Object> data = stockDataAPIService.fetchQuote(stock.getSymbol());
                    if (data != null && "success".equals(data.get("status"))) {
                        double price     = toDouble(data.get("last_price"));
                        double prevClose = toDouble(data.get("previous_close"));
                        long   vol       = toLong(data.get("volume"));

                        if (price     > 0 && !Double.isNaN(price))     stock.setCurrentPrice(price);
                        if (prevClose > 0 && !Double.isNaN(prevClose)) stock.setPreviousClose(prevClose);
                        if (vol       > 0)                              stock.setVolume(vol);

                        stockRepository.save(stock);
                        System.out.println("✅ [Phase 2 Fill] Price saved for " + stock.getSymbol()
                            + " | price=$" + stock.getCurrentPrice()
                            + " vol=" + stock.getVolume());
                        priceFilled++;
                    } else {
                        System.err.println("⚠️  [Phase 2 Fill] No quote data for " + stock.getSymbol() + " (rate limit or empty).");
                    }
                    Thread.sleep(resolveQuoteIntervalMs());
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (Exception e) {
                    System.err.println("❌ [Phase 2 Fill] Error for " + stock.getSymbol() + ": " + e.getMessage());
                    try { Thread.sleep(resolveQuoteIntervalMs()); } catch (Exception ignored) {}
                }
            }
            System.out.println("🏁 [Phase 2 Fill] Price fill complete. Filled " + priceFilled + " stock(s). Entering circular heartbeat…");
        } catch (Exception e) {
            System.err.println("❌ [Phase 2 Fill] Unexpected error: " + e.getMessage());
        }

        // 2b — Perpetual circular heartbeat (round-robin over all stocks)
        System.out.println("🔄 [Phase 2 Heartbeat] Starting perpetual circular price heartbeat...");
        List<Stock> stocks = stockRepository.findAll();
        int idx = 0;
        while (true) {
            if (stocks.isEmpty()) {
                try { Thread.sleep(resolveQuoteIntervalMs()); } catch (Exception ignored) {}
                stocks = stockRepository.findAll();
                continue;
            }
            Stock stock = stocks.get(idx);
            idx = (idx + 1) % stocks.size(); // advance circular pointer
            try {
                Map<String, Object> data = stockDataAPIService.fetchQuote(stock.getSymbol());
                if (data != null && "success".equals(data.get("status"))) {
                    double price     = toDouble(data.get("last_price"));
                    double prevClose = toDouble(data.get("previous_close"));
                    long   vol       = toLong(data.get("volume"));

                    if (price     > 0 && !Double.isNaN(price))     stock.setCurrentPrice(price);
                    if (prevClose > 0 && !Double.isNaN(prevClose)) stock.setPreviousClose(prevClose);
                    if (vol       > 0)                              stock.setVolume(vol);

                    stockRepository.save(stock);
                    System.out.println("✅ [Phase 2 Heartbeat] " + stock.getSymbol()
                        + " -> $" + stock.getCurrentPrice()
                        + " (slot " + idx + "/" + stocks.size() + ")");
                } else {
                    System.err.println("⚠️  [Phase 2 Heartbeat] No quote for " + stock.getSymbol() + " (rate limit or empty).");
                }

                // Full lap complete — refresh stock list to pick up any new DB additions
                if (idx == 0) {
                    System.out.println("🏁 [Phase 2 Heartbeat] Full circular pass complete. Restarting round-robin...");
                    stocks = stockRepository.findAll();
                }

                Thread.sleep(resolveQuoteIntervalMs());
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                System.err.println("❌ [Phase 2 Heartbeat] Skip for " + stock.getSymbol() + ": " + e.getMessage());
                try { Thread.sleep(resolveQuoteIntervalMs()); } catch (Exception ignored) {}
            }
        }
    }

    private long resolveQuoteIntervalMs() {
        if (configuredQuoteIntervalMs >= 0) {
            return configuredQuoteIntervalMs;
        }
        return "alphavantage".equalsIgnoreCase(marketDataProvider) ? 15000L : 1000L;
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

    @Cacheable("stocksByCategory")
    public List<Stock> getStocksByCategory(Long categoryId) {
        return stockRepository.findByCategory_Id(categoryId);
    }

    @Cacheable("categories")
    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    /**
     * Fetch live stock data from external API and enrich the Stock entity.
     */
    @SuppressWarnings("unchecked")
    public Stock getStockDetailsFromAPI(String symbol) {
        Map<String, Object> apiResponse = stockDataAPIService.fetchStockData(symbol);
        if (apiResponse == null || !"success".equals(apiResponse.get("status"))) {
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
