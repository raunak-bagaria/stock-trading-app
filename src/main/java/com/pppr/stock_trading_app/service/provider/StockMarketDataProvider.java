package com.pppr.stock_trading_app.service.provider;

import java.util.Map;

public interface StockMarketDataProvider {

    String getName();

    Map<String, Object> fetchQuote(String symbol);

    Map<String, Object> fetchOverview(String symbol);

    Map<String, Object> fetchStockData(String symbol);

    Map<String, Object> searchStocks(String query);
}
