package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Single Responsibility: handles portfolio business logic.
 */
@Service
public class PortfolioService {

    @Autowired
    private PortfolioRepository portfolioRepository;

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private StockDataAPIService stockDataAPIService;

    @Autowired
    private StockRepository stockRepository;

    public Optional<Portfolio> getPortfolioByUserId(String userId) {
        return portfolioRepository.findByInvestor_UserId(userId);
    }

    public List<Holding> getHoldings(Long portfolioId) {
        return holdingRepository.findByPortfolio_Id(portfolioId);
    }

    @SuppressWarnings("unchecked")
    public Portfolio calculatePerformance(Portfolio portfolio) {
        List<Holding> holdings = holdingRepository.findByPortfolio_Id(portfolio.getId());
        double totalValue = 0.0;
        double investedValue = 0.0;

        // Fetch live API data for current holdings
        if (!holdings.isEmpty()) {
            List<String> symbols = holdings.stream()
                .map(h -> h.getStock() != null ? h.getStock().getSymbol() : null)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

            if (!symbols.isEmpty()) {
                Map<String, Object> apiResponse = stockDataAPIService.fetchMultipleStocks(symbols);
                if ("success".equals(apiResponse.get("status"))) {
                    List<Map<String, Object>> dataArray = (List<Map<String, Object>>) apiResponse.get("data");
                    if (dataArray != null) {
                        for (Map<String, Object> stockData : dataArray) {
                            String symbol = (String) stockData.get("symbol");
                            Object priceObj = stockData.get("last_price");
                            
                            if (symbol != null && priceObj != null) {
                                try {
                                    Double lastPrice = Double.parseDouble(priceObj.toString());
                                    // Sync back to DB for other parts of the app
                                    stockRepository.findBySymbol(symbol).ifPresent(s -> {
                                        s.setCurrentPrice(lastPrice);
                                        stockRepository.save(s);
                                        // Update local holding models for this request
                                        holdings.forEach(h -> {
                                            if (h.getStock() != null && symbol.equals(h.getStock().getSymbol())) {
                                                h.getStock().setCurrentPrice(lastPrice);
                                            }
                                        });
                                    });
                                } catch (Exception e) { /* Ignore parse error */ }
                            }
                        }
                    }
                }
            }
        }

        for (Holding h : holdings) {
            Stock stock = h.getStock();
            if (h.getAvgBuyPrice() != null && h.getQuantity() != null) {
                investedValue += h.getAvgBuyPrice() * h.getQuantity();
            }
            if (stock != null && stock.getCurrentPrice() != null) {
                totalValue += stock.getCurrentPrice() * h.getQuantity();
            }
        }

        portfolio.setInvestedValue(investedValue);
        portfolio.setTotalValue(totalValue);
        portfolio.setTotalReturns(totalValue - investedValue);
        portfolio.setReturnPercentage(investedValue > 0 ? ((totalValue - investedValue) / investedValue) * 100 : 0.0);

        portfolioRepository.save(portfolio);
        return portfolio;
    }
}
