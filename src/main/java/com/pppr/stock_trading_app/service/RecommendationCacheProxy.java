package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.StockRecommendation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Spring Framework Annotations
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Primary;
import org.springframework.beans.factory.annotation.Autowired;

// Java Collection & Concurrency Utilities
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Your Project Models
import com.pppr.stock_trading_app.model.StockRecommendation;

@Service
@Primary
public class RecommendationCacheProxy implements RecommendationProvider {

    @Autowired
    private RecommendationEngineService realEngine;

    // The key is "symbol:userId"
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private final long TTL_MS = 600_000; // 10 minutes

    @Override
    public StockRecommendation getRecommendation(String symbol, String userId) {
        String cacheKey = symbol + ":" + userId;
        CacheEntry entry = cache.get(cacheKey);

        // Logic: (CurrentTime - CreatedAt) > TTL
        if (entry != null && !entry.isExpired(TTL_MS)) {
            System.out.println("[Proxy] Valid cache hit for " + symbol);
            return entry.getRecommendation();
        }

        // Cache Miss or Expired
        if (entry != null) {
            System.out.println("[Proxy] Cache expired for " + symbol + ". Refreshing...");
        }

        StockRecommendation rec = realEngine.getRecommendation(symbol, userId);
        if (rec != null) {
            cache.put(cacheKey, new CacheEntry(rec));
        }

        return rec;
    }

    @Override
    public StockRecommendation getRecommendation(com.pppr.stock_trading_app.model.Stock stock, String userId) {
        String symbol = stock.getSymbol();
        String cacheKey = symbol + ":" + userId;
        CacheEntry entry = cache.get(cacheKey);

        // Logic: (CurrentTime - CreatedAt) > TTL
        if (entry != null && !entry.isExpired(TTL_MS)) {
            System.out.println("[Proxy] Valid cache hit for " + symbol);
            return entry.getRecommendation();
        }

        // Cache Miss or Expired
        if (entry != null) {
            System.out.println("[Proxy] Cache expired for " + symbol + ". Refreshing...");
        }

        StockRecommendation rec = realEngine.getRecommendation(stock, userId);
        if (rec != null) {
            cache.put(cacheKey, new CacheEntry(rec));
        }

        return rec;
    }

    private static class CacheEntry {
        private final StockRecommendation recommendation;
        private final long createdAt;

        public CacheEntry(StockRecommendation recommendation) {
            this.recommendation = recommendation;
            this.createdAt = System.currentTimeMillis();
        }

        public boolean isExpired(long ttlMillis) {
            return (System.currentTimeMillis() - createdAt) > ttlMillis;
        }

        public StockRecommendation getRecommendation() {
            return recommendation;
        }
    }
}
// have not implemented cleanup yet just restart app if mem leak
