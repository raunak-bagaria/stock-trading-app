package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Single Responsibility: handles portfolio business logic.
 */
@Service
public class PortfolioService {

    @Autowired
    private PortfolioRepository portfolioRepository;

    @Autowired
    private HoldingRepository holdingRepository;

    public Optional<Portfolio> getPortfolioByUserId(String userId) {
        return portfolioRepository.findByInvestor_UserId(userId);
    }

    public List<Holding> getHoldings(Long portfolioId) {
        return holdingRepository.findByPortfolio_Id(portfolioId);
    }

    public Portfolio calculatePerformance(Portfolio portfolio) {
        List<Holding> holdings = holdingRepository.findByPortfolio_Id(portfolio.getId());
        double totalValue = 0.0;
        double investedValue = portfolio.getInvestedValue() != null ? portfolio.getInvestedValue() : 0.0;

        for (Holding h : holdings) {
            Stock stock = h.getStock();
            if (stock != null && stock.getCurrentPrice() != null) {
                totalValue += stock.getCurrentPrice() * h.getQuantity();
            }
        }

        portfolio.setTotalValue(totalValue);
        portfolio.setTotalReturns(totalValue - investedValue);
        portfolio.setReturnPercentage(investedValue > 0 ? ((totalValue - investedValue) / investedValue) * 100 : 0.0);

        portfolioRepository.save(portfolio);
        return portfolio;
    }
}
