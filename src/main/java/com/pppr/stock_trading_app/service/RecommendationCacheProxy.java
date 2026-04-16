package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.StockRecommendation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Primary
public class RecommendationCacheProxy implements RecommendationProvider {

    @Autowired
    private RecommendationEngineService realEngine;

    // Single item cache, key is "symbol:userId"
    private final Map<String, CacheEntry<StockRecommendation>> singleCache = new ConcurrentHashMap<>();
    
    // Bulk list cache, key is "userId"
    private final Map<String, CacheEntry<List<StockRecommendation>>> bulkCache = new ConcurrentHashMap<>();

    private final long TTL_MS = 600_000; // 10 minutes

    @Override
    public StockRecommendation getRecommendation(String symbol, String userId) {
        String cacheKey = symbol + ":" + userId;
        CacheEntry<StockRecommendation> entry = singleCache.get(cacheKey);

        if (entry != null && !entry.isExpired(TTL_MS)) {
            System.out.println("[Proxy] Valid cache hit for " + symbol);
            return entry.getData();
        }

        if (entry != null) {
            System.out.println("[Proxy] Cache expired for " + symbol + ". Refreshing...");
        }

        cleanupCache();

        StockRecommendation rec = realEngine.getRecommendation(symbol, userId);
        if (rec != null) {
            singleCache.put(cacheKey, new CacheEntry<>(rec));
        }

        return rec;
    }

    @Override
    public StockRecommendation getRecommendation(com.pppr.stock_trading_app.model.Stock stock, String userId) {
        String symbol = stock.getSymbol();
        String cacheKey = symbol + ":" + userId;
        CacheEntry<StockRecommendation> entry = singleCache.get(cacheKey);

        if (entry != null && !entry.isExpired(TTL_MS)) {
            System.out.println("[Proxy] Valid cache hit for " + symbol);
            return entry.getData();
        }

        if (entry != null) {
            System.out.println("[Proxy] Cache expired for " + symbol + ". Refreshing...");
        }

        cleanupCache();

        StockRecommendation rec = realEngine.getRecommendation(stock, userId);
        if (rec != null) {
            singleCache.put(cacheKey, new CacheEntry<>(rec));
        }

        return rec;
    }

    @Override
    public List<StockRecommendation> getRecommendations(String userId) {
        String cacheKey = userId != null ? userId : "anonymous";
        CacheEntry<List<StockRecommendation>> entry = bulkCache.get(cacheKey);

        if (entry != null && !entry.isExpired(TTL_MS)) {
            System.out.println("[Proxy] Valid BULK cache hit for user: " + cacheKey);
            return entry.getData();
        }

        if (entry != null) {
            System.out.println("[Proxy] BULK cache expired for user: " + cacheKey + ". Refreshing...");
        } else {
            System.out.println("⚡ [Proxy Cache Miss] Computing bulk recommendations for user: " + cacheKey);
        }

        cleanupCache();

        List<StockRecommendation> recs = realEngine.getRecommendations(userId);
        if (recs != null) {
            bulkCache.put(cacheKey, new CacheEntry<>(recs));
        }

        return recs;
    }

    private void cleanupCache() {
        singleCache.entrySet().removeIf(e -> e.getValue().isExpired(TTL_MS));
        bulkCache.entrySet().removeIf(e -> e.getValue().isExpired(TTL_MS));
    }

    private static class CacheEntry<T> {
        private final T data;
        private final long createdAt;

        public CacheEntry(T data) {
            this.data = data;
            this.createdAt = System.currentTimeMillis();
        }

        public boolean isExpired(long ttlMillis) {
            return (System.currentTimeMillis() - createdAt) > ttlMillis;
        }

        public T getData() {
            return data;
        }
    }
}
