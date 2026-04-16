package com.pppr.stock_trading_app.facade;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.service.*;
import com.pppr.stock_trading_app.repository.ExpertRatingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class StockFacade {

    @Autowired
    private StockService stockService;

    @Autowired
    private RecommendationProvider recommendationProvider; // Uses the Proxy!

    @Autowired
    private AuthenticationService authService;

    @Autowired
    private ExpertRatingRepository expertRatingRepository;

    /**
     * Orchestrates the bulk recommendation logic.
     * Moves the loop and auth check out of the controller.
     */
    public List<StockRecommendation> getBulkRecommendations(String authHeader) {
        String userId = (authHeader != null) ? authService.validateToken(authHeader) : null;
        List<Stock> stocks = stockService.getAllStocksWithLiveDetails();
        
        return stocks.stream()
                .map(stock -> recommendationProvider.getRecommendation(stock.getSymbol(), userId))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Orchestrates single stock details + expert ratings.
     */
    public Map<String, Object> getStockDetailPackage(String symbol) {
        Stock stock = stockService.getStockDetailsFromAPI(symbol);
        if (stock == null || stock.getId() == null) return null;

        List<ExpertRating> ratings = expertRatingRepository.findByStock_Id(stock.getId());

        Map<String, Object> response = new HashMap<>();
        response.put("stock", stock);
        response.put("expertRatings", ratings != null ? ratings : new ArrayList<>());
        
        return response;
    }

    /**
     * Orchestrates a single recommendation check.
     */
    public StockRecommendation getSingleRecommendation(String symbol, String authHeader) {
        String userId = (authHeader != null) ? authService.validateToken(authHeader) : null;
        // The Proxy handles the 'Save vs Splurge' logic here
        return recommendationProvider.getRecommendation(symbol, userId);
    }
}