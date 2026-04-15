package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.repository.ExpertRatingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public interface RecommendationProvider {
    StockRecommendation getRecommendation(String symbol, String userId);
}

@Service
public class RecommendationEngineService implements RecommendationProvider{

    @Autowired
    private StockService stockService;

    @Autowired
    private ExpertRatingRepository expertRatingRepository;

    @Autowired
    private UserProfileService userProfileService;

    @Autowired
    private PortfolioService portfolioService;

    @Autowired
    private WatchlistService watchlistService;

    public StockRecommendation getRecommendation(String symbol, String userId) {
        Stock stock = stockService.getStockDetailsFromAPI(symbol);
        return getRecommendation(stock, userId);
    }

    public StockRecommendation getRecommendation(Stock stock, String userId) {
        if (stock == null) {
            return null;
        }

        String symbol = stock.getSymbol();
        String category = stock.getCategory() != null ? stock.getCategory().getName() : "Unknown";

        int score = 50;
        List<String> rationale = new ArrayList<>();
        boolean personalized = false;
        boolean ownsStock = false;
        Fundamentals fundamentals = stock.getFundamentals();

        // 1. Basic Algorithmic Checks
        Double peRatio = (stock.getPeRatio() != null && stock.getPeRatio() > 0) ? stock.getPeRatio() : 
                        (fundamentals != null ? fundamentals.getPeRatio() : null);
        
        if (peRatio != null && peRatio > 0) {
            if (peRatio < 20) {
                score += 15;
                rationale.add("Low PE Ratio (" + String.format("%.2f", peRatio) + ") suggests the stock is undervalued.");
            } else if (peRatio > 40) {
                score -= 15;
                rationale.add("High PE Ratio (" + String.format("%.2f", peRatio) + ") suggests the stock is overvalued.");
            }
        }

        ExchangeData exchangeData = stock.getExchangeData();
        if (exchangeData != null && stock.getCurrentPrice() != null) {
            Double current = stock.getCurrentPrice();
            Double dayHigh = exchangeData.getBidPrice(); // mapped to day_high in APIService
            Double dayLow = exchangeData.getAskPrice();  // mapped to day_low in APIService

            if (dayLow != null && dayLow > 0 && current <= dayLow * 1.05) {
                score += 10;
                rationale.add("Price is trading near the day's low, indicating strong support.");
            } else if (dayHigh != null && dayHigh > 0 && current >= dayHigh * 0.95) {
                score -= 10;
                rationale.add("Price is trading near the day's high, indicating resistance.");
            }
        }

        // 2. Expert Consensus
        if (stock.getId() != null) {
            List<ExpertRating> ratings = expertRatingRepository.findByStock_Id(stock.getId());
            if (ratings != null && !ratings.isEmpty()) {
                int expertScore = 0;
                for (ExpertRating r : ratings) {
                    switch (r.getRating().toLowerCase()) {
                        case "strong buy": expertScore += 20; break;
                        case "buy": expertScore += 10; break;
                        case "sell": expertScore -= 10; break;
                        case "strong sell": expertScore -= 20; break;
                    }
                }
                int avgExpertScore = expertScore / ratings.size();
                score += avgExpertScore;
                rationale.add("Expert consensus modifier applied based on " + ratings.size() + " ratings.");
            }
        }

        // 3. User Personalization (Behavior & Preferences)
        if (userId != null && !userId.isEmpty()) {
            personalized = true;
            Optional<UserProfile> profileOpt = userProfileService.getProfile(userId);
            
            if (profileOpt.isPresent()) {
                UserProfile profile = profileOpt.get();
                // Risk Profile Evaluation
                if ("Low".equalsIgnoreCase(profile.getRiskProfile())) {
                    if (fundamentals != null && fundamentals.getMarketCap() > 1000000000) {
                        score += 10;
                        rationale.add("Fits your Low Risk profile: Large Market Cap stock.");
                    } else {
                        score -= 15;
                        rationale.add("Conflicts with Low Risk profile: High volatility potential.");
                    }
                } else if ("High".equalsIgnoreCase(profile.getRiskProfile())) {
                    score += 5;
                    rationale.add("Fits your High Risk profile: Aggressive growth potential.");
                }

                // Investment Goal Evaluation
                Double divYield = (stock.getDividendYield() != null) ? stock.getDividendYield() :
                                 (fundamentals != null ? fundamentals.getDividendYield() : null);

                if ("Dividends".equalsIgnoreCase(profile.getInvestmentGoals()) && divYield != null) {
                    if (divYield > 3.0) {
                        score += 10;
                        rationale.add("Attractive dividend yield (>3%). Currently at " + String.format("%.2f", divYield) + "%.");
                    }
                }
            }

            Double eps = (stock.getEps() != null) ? stock.getEps() : 
                        (fundamentals != null ? fundamentals.getEps() : null);
            
            if (eps != null) {
                if (eps > 10.0) {
                    score += 15;
                    rationale.add("Strong positive Earnings Per Share (EPS: " + String.format("%.2f", eps) + ") demonstrates robust profitability.");
                } else if (eps < 0) {
                    score -= 20;
                    rationale.add("Negative EPS indicates recent localized unprofitability.");
                }
            }

            Double bookValue = (stock.getBookValue() != null && stock.getBookValue() > 0) ? stock.getBookValue() :
                             (fundamentals != null ? fundamentals.getBookValue() : null);

            if (bookValue != null && bookValue > 0 && stock.getCurrentPrice() != null) {
                double pbRatio = stock.getCurrentPrice() / bookValue;
                if (pbRatio > 8.0) {
                    score -= 15;
                    rationale.add("Price-to-Book ratio is dangerously high (" + String.format("%.2f", pbRatio) + "), indicating speculative overvaluation.");
                } else if (pbRatio > 0 && pbRatio < 2.5) {
                    score += 15;
                    rationale.add("Excellent Price-to-Book ratio (" + String.format("%.2f", pbRatio) + ") signifying strong intrinsic value pricing.");
                }
            }

            if (stock.getVolume() != null) {
                if (stock.getVolume() > 5000000L) {
                    score += 5;
                    rationale.add("High daily trading volume (" + (stock.getVolume()/1000000) + "M) ensures excellent market liquidity for trades.");
                } else if (stock.getVolume() < 500000L) {
                    score -= 5;
                    rationale.add("Lower trading volume means possible spread variations in liquidity.");
                }
            }

            // Portfolio Diversification Check
            Optional<Portfolio> portfolioOpt = portfolioService.getPortfolioByUserId(userId);
            if (portfolioOpt.isPresent()) {
                List<Holding> holdings = portfolioService.getHoldings(portfolioOpt.get().getId());
                ownsStock = holdings.stream().anyMatch(h -> h.getStock().getSymbol().equals(symbol));
                if (ownsStock) {
                    score += 5;
                    rationale.add("You already hold this core asset.");
                } else if (stock.getCategory() != null) {
                    long sameCategoryCount = holdings.stream()
                        .filter(h -> h.getStock().getCategory() != null && h.getStock().getCategory().getId().equals(stock.getCategory().getId()))
                        .count();
                    
                    if (holdings.size() > 0 && (double) sameCategoryCount / holdings.size() > 0.4) {
                        score -= 15;
                        rationale.add("Your portfolio is heavily concentrated in the " + stock.getCategory().getName() + " sector.");
                    } else {
                        score += 5;
                        rationale.add("Adds category diversification to your portfolio.");
                    }
                }
            }

            // Watchlist Boost
            List<Watchlist> watchlists = watchlistService.getWatchlistsByUser(userId);
            boolean inWatchlist = watchlists.stream().anyMatch(w -> w.getStocks().stream().anyMatch(s -> s.getSymbol().equals(symbol)));
            if (inWatchlist) {
                score += 10;
                rationale.add("Stock is in your Watchlist! Increased conviction.");
            }

            // Diagnostic: Check if we have virtually no fundamental data
            if (peRatio == null || peRatio == 0.0) {
                if (eps == null || eps == 0.0) {
                    rationale.add("Note: Detailed fundamental metrics are currently awaiting a refresh from the live exchange stream.");
                }
            }
        }

        // Determine Action
        String action;
        if (score >= 80) action = "STRONG BUY";
        else if (score >= 60) action = "BUY";
        else if (score >= 40) action = ownsStock ? "HOLD" : "NEUTRAL";
        else if (score >= 20) action = "SELL";
        else action = "STRONG SELL";

        StockRecommendation rec = new StockRecommendation(symbol, category, action, Math.min(100, Math.max(0, score)), rationale, personalized);
        // Carry the live price from the DB-loaded Stock so the frontend trade modal
        // gets the real price instead of 0. No extra API call needed — stock is already loaded.
        if (stock.getCurrentPrice() != null && stock.getCurrentPrice() > 0) {
            rec.setCurrentPrice(stock.getCurrentPrice());
        }
        return rec;
    }
}


@Service
@Primary
public class RecommendationCacheProxy implements RecommendationProvider {

    @Autowired
    private RecommendationEngineService realEngine;

    // The key is "symbol:userId"
    private final Map<String, StockRecommendation> cache = new ConcurrentHashMap<>();
    private final long TTL_MS = 600000;

    @Override
    public StockRecommendation getRecommendation(String symbol, String userId) {
        String cacheKey = symbol + ":" + userId;
        CacheEntry entry = cache.get(cacheKey);

        // Logic: (CurrentTime - CreatedAt) > TTL
        if (entry != null && !entry.isExpired(TTL_MS)) {
            System.out.println("[Proxy] Valid cache hit for " + symbol);
            return entry.getRecommendation();
        }

        // Cache Miss or Expired
        if (entry != null) {
            System.out.println("[Proxy] Cache expired for " + symbol + ". Refreshing...");
        }

        StockRecommendation rec = realEngine.getRecommendation(symbol, userId);
        if (rec != null) {
            cache.put(cacheKey, new CacheEntry(rec));
        }

        return rec;
    }
}
// have not implemented cleanup yet just restart app if mem leak
private static class CacheEntry {
    private final StockRecommendation recommendation;
    private final long createdAt;

    public CacheEntry(StockRecommendation recommendation) {
        this.recommendation = recommendation;
        this.createdAt = System.currentTimeMillis();
    }

    public boolean isExpired(long ttlMillis) {
        return (System.currentTimeMillis() - createdAt) > ttlMillis;
    }

    public StockRecommendation getRecommendation() {
        return recommendation;
    }
}