package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.model.StockRecommendation;
import java.util.List;

public interface RecommendationProvider {
    StockRecommendation getRecommendation(String symbol, String userId);
    StockRecommendation getRecommendation(Stock stock, String userId);
    List<StockRecommendation> getRecommendations(String userId);
}
