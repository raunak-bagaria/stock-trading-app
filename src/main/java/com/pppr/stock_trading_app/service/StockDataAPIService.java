package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * Singleton service (Spring @Service beans are singletons by default).
 * Wraps all calls to the external Indian Stock Market API.
 * 
 * Implements the Singleton Design Pattern — only one instance manages
 * the RestTemplate and API communication.
 */
@Service
public class StockDataAPIService {

    private static final String BASE_URL = "https://www.alphavantage.co/query";
    
    @org.springframework.beans.factory.annotation.Value("${app.api.keys}")
    private List<String> apiKeys;

    private int currentKeyIndex = 0;

    private final RestTemplate restTemplate;

    public StockDataAPIService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    private synchronized String getNextApiKey() {
        if (apiKeys == null || apiKeys.isEmpty()) {
            return "";
        }
        String key = apiKeys.get(currentKeyIndex);
        currentKeyIndex = (currentKeyIndex + 1) % apiKeys.size();
        return key;
    }

    /**
     * Fetch real-time price and volume data (fast-moving).
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchQuote(String symbol) {
        try {
            String url = BASE_URL + "?function=GLOBAL_QUOTE&symbol=" + symbol + "&apikey=" + getNextApiKey();
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            Map<String, Object> result = new HashMap<>();

            if (response != null) {
                if (response.containsKey("Note") || response.containsKey("Information")) {
                    System.err.println("⚠️ Rate Limit reached during Quote fetch for " + symbol);
                    return null;
                }
                if (response.containsKey("Global Quote")) {
                    Map<String, Object> quote = (Map<String, Object>) response.get("Global Quote");
                    result.put("last_price", quote.get("05. price"));
                    result.put("previous_close", quote.get("08. previous close"));
                    result.put("volume", quote.get("06. volume"));
                    result.put("symbol", quote.get("01. symbol"));
                    result.put("status", "success");
                    return result;
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Fetch slow-moving fundamental data (one-time fetch).
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchOverview(String symbol) {
        try {
            String url = BASE_URL + "?function=OVERVIEW&symbol=" + symbol + "&apikey=" + getNextApiKey();
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response != null) {
                if (response.containsKey("Note") || response.containsKey("Information")) {
                    System.err.println("⚠️ Rate Limit reached during Overview fetch for " + symbol);
                    return null;
                }
                response.put("status", "success");
                return response;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Compatibility method - fetches both (use sparingly).
     */
    public Map<String, Object> fetchStockData(String symbol) {
        Map<String, Object> quote = fetchQuote(symbol);
        Map<String, Object> overview = fetchOverview(symbol);
        if (quote != null) {
            if (overview != null) quote.putAll(overview);
            return quote;
        }
        return overview;
    }

    /**
     * Search for stocks by name/symbol.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> searchStocks(String query) {
        try {
            String url = BASE_URL + "?function=SYMBOL_SEARCH&keywords=" + query + "&apikey=" + getNextApiKey();
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            return response;
        } catch (Exception e) {
            return Map.of("status", "error", "message", "Search failed for: " + query);
        }
    }

    /**
     * Fetch data for multiple stocks at once.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchMultipleStocks(List<String> symbols) {
        try {
            String symbolList = String.join(",", symbols);
            String url = BASE_URL + "/stock/list?symbols=" + symbolList + "&res=num";
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            return response;
        } catch (Exception e) {
            return Map.of("status", "error", "message", "Failed to fetch batch data");
        }
    }

    /**
     * Fetch available symbols list.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchSymbols() {
        try {
            String url = BASE_URL + "/symbols";
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            return response;
        } catch (Exception e) {
            return Map.of("status", "error", "message", "Failed to fetch symbols");
        }
    }

    /**
     * Build a Fundamentals DTO from Alpha Vantage response data.
     */
    public Fundamentals buildFundamentals(Map<String, Object> data) {
        Fundamentals f = new Fundamentals();
        f.setPeRatio(toDouble(data.get("PERatio")));
        f.setEps(toDouble(data.get("EPS")));
        f.setMarketCap(toDouble(data.get("MarketCapitalization")));
        f.setBookValue(toDouble(data.get("BookValue")));
        f.setDividendYield(toDouble(data.get("DividendYield")));
        return f;
    }

    private double getFuzzy(Map<String, Object> data, String... keys) {
        for (String key : keys) {
            if (data.containsKey(key)) {
                return toDouble(data.get(key));
            }
        }
        return 0.0;
    }

    /**
     * Build an ExchangeData DTO from API response data.
     */
    public ExchangeData buildExchangeData(Map<String, Object> data, String exchange) {
        ExchangeData ed = new ExchangeData();
        ed.setExchangeName(exchange);
        ed.setBidPrice(toDouble(data.get("day_high")));
        ed.setAskPrice(toDouble(data.get("day_low")));
        ed.setTradingVolume(data.get("volume") != null ? data.get("volume").toString() : "0");
        return ed;
    }

    private double toDouble(Object val) {
        if (val == null) return 0.0;
        if (val instanceof Number) return ((Number) val).doubleValue();
        try { return Double.parseDouble(val.toString()); } catch (Exception e) { return 0.0; }
    }
}
