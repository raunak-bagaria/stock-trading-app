package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.service.provider.StockDataProviderFactory;
import com.pppr.stock_trading_app.service.provider.StockMarketDataProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;

/**
 * Singleton service (Spring @Service beans are singletons by default).
 * Wraps all calls to the external Indian Stock Market API.
 * 
 * Implements the Singleton Design Pattern — only one instance manages
 * the RestTemplate and API communication.
 */
@Service
public class StockDataAPIService {

    @Value("${app.marketdata.provider:yfinance}")
    private String primaryProvider;

    @Value("${app.marketdata.fallback:alphavantage}")
    private String fallbackProvider;

    private final StockDataProviderFactory providerFactory;

    public StockDataAPIService(StockDataProviderFactory providerFactory) {
        this.providerFactory = providerFactory;
    }

    /**
     * Fetch real-time price and volume data (fast-moving).
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchQuote(String symbol) {
        return callProviderWithFallback(p -> p.fetchQuote(symbol));
    }

    /**
     * Fetch slow-moving fundamental data (one-time fetch).
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchOverview(String symbol) {
        return callProviderWithFallback(p -> p.fetchOverview(symbol));
    }

    /**
     * Compatibility method - fetches both (use sparingly).
     */
        @SuppressWarnings("unchecked")
    public Map<String, Object> fetchStockData(String symbol) {
        Map<String, Object> stockPayload = callProviderWithFallback(p -> p.fetchStockData(symbol));
        Map<String, Object> quote = fetchQuote(symbol);
        Map<String, Object> overview = fetchOverview(symbol);

        if (!isSuccess(stockPayload) && !isSuccess(quote) && !isSuccess(overview)) {
            return Map.of("status", "error", "message", "Unable to fetch stock data");
        }

        Map<String, Object> stockData = null;
        if (stockPayload != null) {
            Object nestedData = stockPayload.get("data");
            if (nestedData instanceof Map<?, ?> nestedMap) {
            stockData = (Map<String, Object>) nestedMap;
            } else {
            stockData = stockPayload;
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("company_name", firstStringOrDefault(stockData, firstStringOrDefault(overview, symbol, "Name", "name", "Symbol"), "company_name", "Name", "name", "Symbol"));
        data.put("last_price", firstRaw(stockData,
            getRaw(quote, "last_price", "regularMarketPrice", "price"),
            "last_price", "regularMarketPrice", "price"));
        data.put("previous_close", firstRaw(stockData,
            getRaw(quote, "previous_close", "regularMarketPreviousClose", "previousClose"),
            "previous_close", "regularMarketPreviousClose", "previousClose"));
        data.put("volume", firstRaw(stockData,
            getRaw(quote, "volume", "regularMarketVolume"),
            "volume", "regularMarketVolume"));
        data.put("day_high", firstRaw(stockData,
            getRaw(quote, "day_high", "regularMarketDayHigh", "dayHigh"),
            "day_high", "regularMarketDayHigh", "dayHigh"));
        data.put("day_low", firstRaw(stockData,
            getRaw(quote, "day_low", "regularMarketDayLow", "dayLow"),
            "day_low", "regularMarketDayLow", "dayLow"));
        data.put("market_cap", firstRaw(stockData,
            getRaw(overview, "MarketCapitalization", "marketCap", "market_cap"),
            "market_cap", "MarketCapitalization", "marketCap"));
        data.put("pe_ratio", firstRaw(stockData,
            getRaw(overview, "PERatio", "trailingPE", "pe_ratio"),
            "pe_ratio", "PERatio", "trailingPE"));
        data.put("earnings_per_share", firstRaw(stockData,
            getRaw(overview, "EPS", "trailingEps", "earnings_per_share"),
            "earnings_per_share", "EPS", "trailingEps"));
        data.put("book_value", firstRaw(stockData,
            getRaw(overview, "BookValue", "bookValue", "book_value"),
            "book_value", "BookValue", "bookValue"));
        data.put("dividend_yield", firstRaw(stockData,
            getRaw(overview, "DividendYield", "dividendYield", "dividend_yield"),
            "dividend_yield", "DividendYield", "dividendYield"));

        Map<String, Object> normalized = new HashMap<>();
        normalized.put("status", "success");
        normalized.put("exchange", firstStringOrDefault(stockPayload,
            firstStringOrDefault(quote, inferExchange(symbol), "exchange", "exchangeName"),
            "exchange", "exchangeName"));
        normalized.put("data", data);
        return normalized;
    }

    /**
     * Search for stocks by name/symbol.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> searchStocks(String query) {
        Map<String, Object> response = callProviderWithFallback(p -> p.searchStocks(query));
        if (response == null) {
            return Map.of("status", "error", "message", "Search failed for: " + query);
        }
        return response;
    }

    /**
     * Fetch data for multiple stocks at once.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchMultipleStocks(List<String> symbols) {
        List<Map<String, Object>> results = new ArrayList<>();
        for (String symbol : symbols) {
            Map<String, Object> stock = fetchStockData(symbol);
            if (isSuccess(stock)) {
                results.add(stock);
            }
        }
        return Map.of("status", "success", "data", results);
    }

    /**
     * Fetch available symbols list.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchSymbols() {
        return Map.of("status", "error", "message", "Symbol catalog not supported by current providers");
    }

    /**
     * Build a Fundamentals DTO from Alpha Vantage response data.
     */
    public Fundamentals buildFundamentals(Map<String, Object> data) {
        Fundamentals f = new Fundamentals();
        f.setPeRatio(getFuzzy(data, "PERatio", "pe_ratio", "trailingPE"));
        f.setEps(getFuzzy(data, "EPS", "earnings_per_share", "trailingEps"));
        f.setMarketCap(getFuzzy(data, "MarketCapitalization", "market_cap", "marketCap"));
        f.setBookValue(getFuzzy(data, "BookValue", "book_value", "bookValue"));
        f.setDividendYield(getFuzzy(data, "DividendYield", "dividend_yield", "dividendYield"));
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
        ed.setBidPrice(getFuzzy(data, "day_high", "03. high", "regularMarketDayHigh", "dayHigh"));
        ed.setAskPrice(getFuzzy(data, "day_low", "04. low", "regularMarketDayLow", "dayLow"));
        Object volumeRaw = getRaw(data, "volume", "regularMarketVolume");
        ed.setTradingVolume(volumeRaw != null ? volumeRaw.toString() : "0");
        return ed;
    }

    private Map<String, Object> callProviderWithFallback(Function<StockMarketDataProvider, Map<String, Object>> operation) {
        StockMarketDataProvider primary = providerFactory.getProvider(primaryProvider).orElse(null);
        if (primary != null) {
            Map<String, Object> result = safeInvoke(primary, operation);
            if (isSuccess(result)) {
                return result;
            }
        }

        StockMarketDataProvider fallback = providerFactory.getProvider(fallbackProvider).orElse(null);
        if (fallback != null && (primary == null || !fallback.getName().equalsIgnoreCase(primary.getName()))) {
            Map<String, Object> result = safeInvoke(fallback, operation);
            if (isSuccess(result)) {
                return result;
            }
        }

        return null;
    }

    private Map<String, Object> safeInvoke(StockMarketDataProvider provider, Function<StockMarketDataProvider, Map<String, Object>> operation) {
        try {
            return operation.apply(provider);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isSuccess(Map<String, Object> response) {
        return response != null && "success".equals(response.get("status"));
    }

    private Object getRaw(Map<String, Object> data, String... keys) {
        if (data == null) return null;
        for (String key : keys) {
            if (data.containsKey(key) && data.get(key) != null) {
                return data.get(key);
            }
        }
        return null;
    }

    private String firstString(Map<String, Object> data, String... keys) {
        Object value = getRaw(data, keys);
        return value == null ? null : value.toString();
    }

    private Object firstRaw(Map<String, Object> data, Object fallbackValue, String... keys) {
        Object value = getRaw(data, keys);
        return value != null ? value : fallbackValue;
    }

    private String firstStringOrDefault(Map<String, Object> data, String defaultValue, String... keys) {
        String value = firstString(data, keys);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    private String inferExchange(String symbol) {
        if (symbol == null) return "NSE";
        if (symbol.endsWith(".NS")) return "NSE";
        if (symbol.endsWith(".BO")) return "BSE";
        return "US";
    }

    private double toDouble(Object val) {
        if (val == null) return 0.0;
        if (val instanceof Number) return ((Number) val).doubleValue();
        try { return Double.parseDouble(val.toString().replace(",", "")); } catch (Exception e) { return 0.0; }
    }
}
