package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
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

        // Use current_price from DB (kept fresh by the background heartbeat).
        // investedValue uses avg_buy_price — the permanent cost basis locked in at trade time.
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

    public Map<String, Object> getPortfolioAnalysis(Portfolio portfolio, List<Holding> holdings, String riskProfile) {
        Map<String, Object> analysis = new HashMap<>();

        Map<String, Double> sectorAllocation = new HashMap<>();
        double annualDividendIncome = 0.0;
        double weightedPeSum = 0.0;
        double weightedMcapSum = 0.0;
        double totalInvestedForAverages = 0.0;
        double totalCurrentValue = 0.0;

        for (Holding h : holdings) {
            Stock stock = h.getStock();
            if (stock == null) continue;

            double holdingCurrentValue = (stock.getCurrentPrice() != null ? stock.getCurrentPrice() : 0.0) * h.getQuantity();
            if (holdingCurrentValue <= 0) continue;

            totalCurrentValue += holdingCurrentValue;

            // Sector Allocation
            String category = stock.getCategory() != null ? stock.getCategory().getName() : "Unknown";
            sectorAllocation.put(category, sectorAllocation.getOrDefault(category, 0.0) + holdingCurrentValue);

            // Dividend Income
            if (stock.getDividendYield() != null) {
                annualDividendIncome += holdingCurrentValue * (stock.getDividendYield() / 100.0);
            }

            // Fundamentals
            if (stock.getPeRatio() != null) {
                weightedPeSum += stock.getPeRatio() * holdingCurrentValue;
                totalInvestedForAverages += holdingCurrentValue;
            }
            if (stock.getMarketCap() != null) {
                weightedMcapSum += stock.getMarketCap() * holdingCurrentValue;
            }
        }

        // Convert Sector Values to Percentages
        if (totalCurrentValue > 0) {
            for (Map.Entry<String, Double> entry : sectorAllocation.entrySet()) {
                sectorAllocation.put(entry.getKey(), (entry.getValue() / totalCurrentValue) * 100.0);
            }
        }

        double avgPeRatio = totalInvestedForAverages > 0 ? weightedPeSum / totalInvestedForAverages : 0.0;
        double avgMarketCap = totalCurrentValue > 0 ? weightedMcapSum / totalCurrentValue : 0.0;

        // Risk Alignment Logic
        String riskAlignmentObj = evaluateRiskAlignment(riskProfile, avgMarketCap, sectorAllocation);

        analysis.put("sectorAllocation", sectorAllocation);
        analysis.put("annualDividendIncome", annualDividendIncome);
        analysis.put("avgPeRatio", avgPeRatio);
        analysis.put("avgMarketCap", avgMarketCap);
        analysis.put("riskAlignment", riskAlignmentObj);

        return analysis;
    }

    private String evaluateRiskAlignment(String riskProfile, double avgMarketCap, Map<String, Double> sectorAllocation) {
        if (riskProfile == null) riskProfile = "Moderate";

        boolean hasSmallCaps = avgMarketCap > 0 && avgMarketCap < 2000000000.0; // 2B USD approximation
        double techExposure = sectorAllocation.getOrDefault("Technology", 0.0);

        if ("Conservative".equalsIgnoreCase(riskProfile)) {
            if (hasSmallCaps || techExposure > 40.0) {
                return "Warning: Your portfolio indicates aggressive exposure (High Tech/Small Caps) but your profile is Conservative.";
            } else {
                return "Good: Your portfolio aligns well with a Conservative risk profile.";
            }
        } else if ("Aggressive".equalsIgnoreCase(riskProfile)) {
            if (!hasSmallCaps && techExposure < 20.0) {
                return "Notice: Your portfolio is relatively conservative compared to your Aggressive risk profile.";
            } else {
                return "Good: Your portfolio aligns well with an Aggressive risk profile.";
            }
        }
        return "Moderate: Your portfolio is reasonably balanced.";
    }

}
