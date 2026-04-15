package com.pppr.stock_trading_app.config;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.repository.*;
import com.pppr.stock_trading_app.service.StockDataAPIService;
import com.pppr.stock_trading_app.service.StockService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.annotation.Value;


import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
@Profile("!test")  // Skip entirely during integration tests — no DB/API access needed
public class DataInitializer {

    @Value("${app.seed.overview.cooldown-ms:15000}")
    private long seedCooldownMs;


    @Bean
    public CommandLineRunner loadData(
            StockRepository stockRepository,
            CategoryRepository categoryRepository,
            StockDataAPIService stockDataAPIService,
            StockService stockService,
            OrderRepository orderRepository,
            HoldingRepository holdingRepository,
            ExpertRatingRepository expertRatingRepository) {
        return args -> {

            // Lean Portfolio: US & Indian Nifty-50 Representative Stocks
            Map<String, List<String>> sectorMap = new LinkedHashMap<>();
            sectorMap.put("Technology", Arrays.asList("AAPL", "MSFT", "NVDA", "TCS.NS", "INFY.NS", "HCLTECH.NS", "WIPRO.NS"));
            sectorMap.put("Semiconductors", Arrays.asList("AMD", "INTC", "AVGO"));
            sectorMap.put("Financials", Arrays.asList("JPM", "BAC", "V", "HDFCBANK.NS", "ICICIBANK.NS", "SBIN.NS", "KOTAKBANK.NS", "AXISBANK.NS"));
            sectorMap.put("Healthcare", Arrays.asList("JNJ", "UNH", "PFE", "SUNPHARMA.NS", "DRREDDY.NS", "CIPLA.NS"));
            sectorMap.put("Retail", Arrays.asList("AMZN", "WMT", "COST", "TITAN.NS", "ASIANPAINT.NS"));
            sectorMap.put("Energy", Arrays.asList("XOM", "CVX", "COP", "RELIANCE.NS", "ONGC.NS", "NTPC.NS"));
            sectorMap.put("Automotive", Arrays.asList("TSLA", "TM", "F", "TATAMOTORS.NS", "MARUTI.NS", "M&M.NS"));
            sectorMap.put("Communications", Arrays.asList("DIS", "NFLX", "T", "BHARTIARTL.NS"));
            sectorMap.put("Software", Arrays.asList("ADBE", "CRM", "ORCL"));
            sectorMap.put("Industrials", Arrays.asList("CAT", "BA", "GE", "LT.NS", "ULTRACEMCO.NS"));
            sectorMap.put("Consumer Goods", Arrays.asList("HINDUNILVR.NS", "ITC.NS", "NESTLEIND.NS", "BRITANNIA.NS"));


            // Seed categories if missing
            List<Category> newCategories = new ArrayList<>();
            for (String sectorName : sectorMap.keySet()) {
                if (categoryRepository.findByName(sectorName).isEmpty()) {
                    Category c = new Category();
                    c.setName(sectorName);
                    c.setDescription(sectorName + " Sector Companies");
                    c.setType("Sector");
                    newCategories.add(c);
                }
            }
            if (!newCategories.isEmpty()) {
                categoryRepository.saveAll(newCategories);
                System.out.println("✅ " + newCategories.size() + " New Categories seeded!");
            }

            // Seed or Enrich Global stocks
            List<String> syncSymbols = new ArrayList<>();
            List<Stock> existingStocks = stockRepository.findAll();

            // Clean up old Indian stocks to ensure a fresh Global experience
            Set<String> allGlobalSymbols = new HashSet<>();
            sectorMap.values().forEach(allGlobalSymbols::addAll);

            List<Stock> obsoleteStocks = existingStocks.stream()
                    .filter(s -> !allGlobalSymbols.contains(s.getSymbol()))
                    .collect(Collectors.toList());
            if (!obsoleteStocks.isEmpty()) {
                System.out.println(
                        "🧹 Found " + obsoleteStocks.size() + " old Indian stocks. Cleaning up dependencies...");

                Set<Long> obsoleteIds = obsoleteStocks.stream().map(Stock::getId).collect(Collectors.toSet());

                // Cascading Wipe: Orders
                List<Order> relatedOrders = orderRepository.findAll().stream()
                        .filter(o -> o.getStock() != null && obsoleteIds.contains(o.getStock().getId()))
                        .collect(Collectors.toList());
                if (!relatedOrders.isEmpty()) {
                    System.out.println("   - Removing " + relatedOrders.size() + " related Orders...");
                    orderRepository.deleteAll(relatedOrders);
                }

                // Cascading Wipe: Holdings
                List<Holding> relatedHoldings = holdingRepository.findAll().stream()
                        .filter(h -> h.getStock() != null && obsoleteIds.contains(h.getStock().getId()))
                        .collect(Collectors.toList());
                if (!relatedHoldings.isEmpty()) {
                    System.out.println("   - Removing " + relatedHoldings.size() + " related Holdings...");
                    holdingRepository.deleteAll(relatedHoldings);
                }

                // Cascading Wipe: ExpertRatings
                List<ExpertRating> relatedRatings = expertRatingRepository.findAll().stream()
                        .filter(r -> r.getStock() != null && obsoleteIds.contains(r.getStock().getId()))
                        .collect(Collectors.toList());
                if (!relatedRatings.isEmpty()) {
                    System.out.println("   - Removing " + relatedRatings.size() + " related ExpertRatings...");
                    expertRatingRepository.deleteAll(relatedRatings);
                }

                System.out.println("🧹 Finally removing old Indian stocks for Global Pivot...");
                stockRepository.deleteAll(obsoleteStocks);
                existingStocks.removeAll(obsoleteStocks);
            }

            // Phase 3: Lean-30 Dynamic Seeding & One-Time Enrichment
            System.out.println("🚀 [Discovery] Analyzing 30-stock portfolio for missing fundamentals...");

            for (Map.Entry<String, List<String>> entry : sectorMap.entrySet()) {
                Category cat = categoryRepository.findByName(entry.getKey()).orElse(null);

                for (String symbol : entry.getValue()) {
                    Stock stock = stockRepository.findBySymbol(symbol).orElse(new Stock());
                    stock.setSymbol(symbol);
                    stock.setCategory(cat);

                    // Guard: only fetch OVERVIEW if fundamentals were NEVER populated.
                    // Use marketCap as the reliable "ever-fetched" indicator — it is
                    // always a large positive number for any listed company, unlike
                    // peRatio/eps which can legitimately be zero (e.g. loss-making stocks).
                    boolean fundamentalsNeverFetched = stock.getMarketCap() == null
                            || stock.getMarketCap() == 0.0
                            || Double.isNaN(stock.getMarketCap());

                    if (fundamentalsNeverFetched) {
                        System.out.println("🔍 [Discovery] Fetching one-time Fundamentals for " + symbol + "...");
                        Map<String, Object> overview = stockDataAPIService.fetchOverview(symbol);

                        if (overview != null && "success".equals(overview.get("status"))) {
                            String apiName = (String) overview.get("Name");
                            if (apiName != null && !apiName.trim().isEmpty()) {
                                stock.setName(apiName);
                            }
                            
                            double mktCap = toDouble(overview.get("MarketCapitalization"));
                            if (mktCap != 0 && !Double.isNaN(mktCap)) stock.setMarketCap(mktCap);
                            
                            double pe = toDouble(overview.get("PERatio"));
                            if (pe != 0 && !Double.isNaN(pe)) stock.setPeRatio(pe);
                            
                            double eps = toDouble(overview.get("EPS"));
                            if (eps != 0 && !Double.isNaN(eps)) stock.setEps(eps);
                            
                            double bv = toDouble(overview.get("BookValue"));
                            if (bv != 0 && !Double.isNaN(bv)) stock.setBookValue(bv);
                            
                            double dy = toDouble(overview.get("DividendYield"));
                            if (dy != 0 && !Double.isNaN(dy)) stock.setDividendYield(dy);
                            
                            System.out.println("   ✅ Stored Fundamentals for " + symbol);
                        } else {
                            // Fallback name if API fails/blocked
                            if (stock.getName() == null)
                                stock.setName(symbol + " Corp");
                        }

                        stockRepository.save(stock);

                        // API COOLDOWN: Respected via application.properties (e.g. 15s for AlphaVantage, 0.5s for yf-sidecar)
                        if (seedCooldownMs > 0) {
                            System.out.println("⏳ Cooling down API (" + (seedCooldownMs / 1000.0) + "s)...");
                            Thread.sleep(seedCooldownMs);
                        }

                    } else {
                        stockRepository.save(stock); // Refresh category linkage
                    }
                }
            }

            System.out.println("🏁 [Discovery] 30-stock baseline sync complete.");
            
            // NOW and ONLY NOW start the background heartbeat for fast-moving price updates
            stockService.startHeartbeat();
        };
    }

    private void applyBaseline(Stock stock, String symbol, String sector) {
        // Method removed as requested for dynamic data approach
    }

    private double toDouble(Object val) {
        if (val == null)
            return 0.0;
        if (val instanceof Number)
            return ((Number) val).doubleValue();
        try {
            return Double.parseDouble(val.toString());
        } catch (Exception e) {
            return 0.0;
        }
    }

    private long toLong(Object val) {
        if (val == null)
            return 0L;
        if (val instanceof Number)
            return ((Number) val).longValue();
        try {
            return Long.parseLong(val.toString());
        } catch (Exception e) {
            return 0L;
        }
    }
}
