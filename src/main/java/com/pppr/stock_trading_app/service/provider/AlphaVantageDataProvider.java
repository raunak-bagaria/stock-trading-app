package com.pppr.stock_trading_app.service.provider;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AlphaVantageDataProvider implements StockMarketDataProvider {

    private static final String BASE_URL = "https://www.alphavantage.co/query";

    @Value("${app.api.keys:}")
    private List<String> apiKeys;

    private int currentKeyIndex = 0;

    private final RestTemplate restTemplate;

    public AlphaVantageDataProvider(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public String getName() {
        return "alphavantage";
    }

    private synchronized String getNextApiKey() {
        if (apiKeys == null || apiKeys.isEmpty()) {
            return "";
        }
        String key = apiKeys.get(currentKeyIndex);
        currentKeyIndex = (currentKeyIndex + 1) % apiKeys.size();
        return key;
    }

    @SuppressWarnings("unchecked")
    @Override
    public Map<String, Object> fetchQuote(String symbol) {
        try {
            String url = BASE_URL + "?function=GLOBAL_QUOTE&symbol=" + symbol + "&apikey=" + getNextApiKey();
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response == null || response.containsKey("Note") || response.containsKey("Information")) {
                return null;
            }

            Map<String, Object> quote = (Map<String, Object>) response.get("Global Quote");
            if (quote == null || quote.isEmpty()) {
                return null;
            }

            Map<String, Object> result = new HashMap<>();
            result.put("status", "success");
            result.put("symbol", quote.get("01. symbol"));
            result.put("last_price", quote.get("05. price"));
            result.put("previous_close", quote.get("08. previous close"));
            result.put("volume", quote.get("06. volume"));
            result.put("day_high", quote.get("03. high"));
            result.put("day_low", quote.get("04. low"));
            return result;
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public Map<String, Object> fetchOverview(String symbol) {
        try {
            String url = BASE_URL + "?function=OVERVIEW&symbol=" + symbol + "&apikey=" + getNextApiKey();
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response == null || response.containsKey("Note") || response.containsKey("Information")) {
                return null;
            }
            response.put("status", "success");
            return response;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public Map<String, Object> fetchStockData(String symbol) {
        Map<String, Object> quote = fetchQuote(symbol);
        Map<String, Object> overview = fetchOverview(symbol);

        if (quote == null && overview == null) {
            return Map.of("status", "error", "message", "Unable to fetch stock data");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("company_name", firstStringOrDefault(overview, symbol, "Name", "Symbol"));
        data.put("last_price", quote != null ? quote.get("last_price") : null);
        data.put("previous_close", quote != null ? quote.get("previous_close") : null);
        data.put("volume", quote != null ? quote.get("volume") : null);
        data.put("day_high", quote != null ? quote.get("day_high") : null);
        data.put("day_low", quote != null ? quote.get("day_low") : null);
        data.put("market_cap", overview != null ? overview.get("MarketCapitalization") : null);
        data.put("pe_ratio", overview != null ? overview.get("PERatio") : null);
        data.put("earnings_per_share", overview != null ? overview.get("EPS") : null);
        data.put("book_value", overview != null ? overview.get("BookValue") : null);
        data.put("dividend_yield", overview != null ? overview.get("DividendYield") : null);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("exchange", inferExchange(symbol));
        response.put("data", data);
        return response;
    }

    @SuppressWarnings("unchecked")
    @Override
    public Map<String, Object> searchStocks(String query) {
        try {
            String url = BASE_URL + "?function=SYMBOL_SEARCH&keywords=" + query + "&apikey=" + getNextApiKey();
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response == null) {
                return Map.of("status", "error", "message", "Search failed for: " + query);
            }
            response.putIfAbsent("status", "success");
            return response;
        } catch (Exception e) {
            return Map.of("status", "error", "message", "Search failed for: " + query);
        }
    }

    private String inferExchange(String symbol) {
        if (symbol == null) return "NSE";
        if (symbol.endsWith(".NS")) return "NSE";
        if (symbol.endsWith(".BO")) return "BSE";
        return "US";
    }

    private String firstString(Map<String, Object> map, String... keys) {
        if (map == null) return null;
        for (String key : keys) {
            Object value = map.get(key);
            if (value != null && !value.toString().isBlank()) {
                return value.toString();
            }
        }
        return null;
    }

    private String firstStringOrDefault(Map<String, Object> map, String defaultValue, String... keys) {
        String value = firstString(map, keys);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}
