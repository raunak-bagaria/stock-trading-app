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

    private static final String BASE_URL = "https://military-jobye-haiqstudios-14f59639.koyeb.app";

    private final RestTemplate restTemplate;

    public StockDataAPIService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Fetch stock data from external API.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchStockData(String symbol) {
        try {
            String url = BASE_URL + "/stock?symbol=" + symbol + "&res=num";
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            return response;
        } catch (Exception e) {
            return Map.of("status", "error", "message", "Failed to fetch data for " + symbol);
        }
    }

    /**
     * Search for stocks by name/symbol.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> searchStocks(String query) {
        try {
            String url = BASE_URL + "/search?q=" + query;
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
     * Build a Fundamentals DTO from API response data.
     */
    public Fundamentals buildFundamentals(Map<String, Object> data) {
        Fundamentals f = new Fundamentals();
        f.setPeRatio(toDouble(data.get("pe_ratio")));
        f.setEps(toDouble(data.get("earnings_per_share")));
        f.setMarketCap(toDouble(data.get("market_cap")));
        f.setBookValue(toDouble(data.get("book_value")));
        f.setDividendYield(toDouble(data.get("dividend_yield")));
        return f;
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
