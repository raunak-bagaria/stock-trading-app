package com.pppr.stock_trading_app.service.provider;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
public class YFinanceDataProvider implements StockMarketDataProvider {

    @Value("${app.yfinance.base-url:http://localhost:8001}")
    private String yfinanceBaseUrl;

    private final RestTemplate restTemplate;

    public YFinanceDataProvider(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public String getName() {
        return "yfinance";
    }

    @SuppressWarnings("unchecked")
    @Override
    public Map<String, Object> fetchQuote(String symbol) {
        try {
            String safeSymbol = URLEncoder.encode(symbol, StandardCharsets.UTF_8);
            return restTemplate.getForObject(yfinanceBaseUrl + "/quote/" + safeSymbol, Map.class);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public Map<String, Object> fetchOverview(String symbol) {
        try {
            String safeSymbol = URLEncoder.encode(symbol, StandardCharsets.UTF_8);
            return restTemplate.getForObject(yfinanceBaseUrl + "/overview/" + safeSymbol, Map.class);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public Map<String, Object> fetchStockData(String symbol) {
        try {
            String safeSymbol = URLEncoder.encode(symbol, StandardCharsets.UTF_8);
            return restTemplate.getForObject(yfinanceBaseUrl + "/stock/" + safeSymbol, Map.class);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public Map<String, Object> searchStocks(String query) {
        try {
            String safeQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
            return restTemplate.getForObject(yfinanceBaseUrl + "/search?q=" + safeQuery, Map.class);
        } catch (Exception e) {
            return Map.of("status", "error", "message", "Search failed for: " + query);
        }
    }
}
