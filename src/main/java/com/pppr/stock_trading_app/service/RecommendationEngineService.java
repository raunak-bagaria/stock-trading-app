package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.repository.ExpertRatingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Scores a single Stock against a given user context.
 *
 * Performance design:
 *  - The bulk /recommendations endpoint fetches user context (profile, portfolio,
 *    holdings, watchlist) ONCE before the loop, then passes it via RecommendationContext
 *    so no per-stock DB queries are needed for user data.
 *  - Expert ratings are bulk-fetched in one query for all stocks at once.
 *  - Stocks are then scored in parallel via parallelStream.
 *
 * Net result: ~250 sequential DB round-trips → 2 DB round-trips + parallel CPU scoring.
 */
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class RecommendationEngineService implements RecommendationProvider {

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

    // -------------------------------------------------------------------------
    // Public API — single stock, fetches its own context (used by cache proxy)
    // -------------------------------------------------------------------------

    @Override
    public StockRecommendation getRecommendation(String symbol, String userId) {
        Stock stock = stockService.getStockDetailsFromAPI(symbol);
        return getRecommendation(stock, userId);
    }

    /** Single-stock scoring with on-demand context fetch (used by cache proxy). */
    public StockRecommendation getRecommendation(Stock stock, String userId) {
        if (stock == null) return null;
        RecommendationContext ctx = buildContext(userId);
        List<ExpertRating> ratings = stock.getId() != null
                ? expertRatingRepository.findByStock_Id(stock.getId())
                : Collections.emptyList();
        return score(stock, ctx, ratings);
    }

    // -------------------------------------------------------------------------
    // Bulk API — pre-fetches context once, scores all stocks in parallel
    // -------------------------------------------------------------------------

    /**
     * Cached wrapper for the bulk endpoint. Eliminates processing latency.
     * The cache key is the user ID. Recomputed effortlessly when cache expires.
     */
    @Cacheable(value = "globalRecommendations", key = "#userId == null ? 'anonymous' : #userId")
    public List<StockRecommendation> getCachedRecommendations(String userId) {
        System.out.println("⚡ [Cache Miss] Computing recommendations for user: " + (userId == null ? "anonymous" : userId));
        List<Stock> stocks = stockService.getAllStocksWithLiveDetails();
        return getRecommendations(stocks, userId);
    }

    /**
     * Score a list of stocks efficiently.
     * User context is fetched exactly once; expert ratings in one bulk query.
     * Stocks are scored in parallel using the common ForkJoinPool.
     */
    public List<StockRecommendation> getRecommendations(List<Stock> stocks, String userId) {
        if (stocks == null || stocks.isEmpty()) return Collections.emptyList();

        // 1. Fetch user-level context once (4 DB queries total, not 4 × N)
        RecommendationContext ctx = buildContext(userId);

        // 2. Bulk-fetch all expert ratings in a single query
        List<Long> stockIds = stocks.stream()
                .map(Stock::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        Map<Long, List<ExpertRating>> ratingsByStockId = stockIds.isEmpty()
                ? Collections.emptyMap()
                : expertRatingRepository.findByStock_IdIn(stockIds).stream()
                        .collect(Collectors.groupingBy(r -> r.getStock().getId()));

        // 3. Score all stocks in parallel — pure CPU work, no I/O inside
        return stocks.parallelStream()
                .map(stock -> score(stock, ctx,
                        ratingsByStockId.getOrDefault(stock.getId(), Collections.emptyList())))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    /** Fetch the user's profile, portfolio, holdings and watchlist in one shot. */
    private RecommendationContext buildContext(String userId) {
        if (userId == null || userId.isEmpty()) {
            return new RecommendationContext(null, null, Collections.emptyList(), Collections.emptyList());
        }
        UserProfile profile = userProfileService.getProfile(userId).orElse(null);

        List<Holding> holdings = Collections.emptyList();
        Optional<Portfolio> portfolioOpt = portfolioService.getPortfolioByUserId(userId);
        if (portfolioOpt.isPresent()) {
            holdings = portfolioService.getHoldings(portfolioOpt.get().getId());
        }

        List<Watchlist> watchlists = watchlistService.getWatchlistsByUser(userId);
        return new RecommendationContext(userId, profile, holdings, watchlists);
    }

    /** Pure scoring logic — no DB calls. */
    private StockRecommendation score(Stock stock, RecommendationContext ctx, List<ExpertRating> ratings) {
        if (stock == null) return null;

        String symbol   = stock.getSymbol();
        String category = stock.getCategory() != null ? stock.getCategory().getName() : "Unknown";

        int score = 50;
        List<String> rationale = new ArrayList<>();
        boolean personalized = ctx.userId() != null;
        boolean ownsStock    = false;
        Fundamentals fundamentals = stock.getFundamentals();

        // ── 1. Technical / Fundamental Checks ────────────────────────────────

        Double peRatio = (stock.getPeRatio() != null && stock.getPeRatio() > 0)
                ? stock.getPeRatio()
                : (fundamentals != null ? fundamentals.getPeRatio() : null);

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
            Double current  = stock.getCurrentPrice();
            Double dayHigh  = exchangeData.getBidPrice();
            Double dayLow   = exchangeData.getAskPrice();

            if (dayLow != null && dayLow > 0 && current <= dayLow * 1.05) {
                score += 10;
                rationale.add("Price is trading near the day's low, indicating strong support.");
            } else if (dayHigh != null && dayHigh > 0 && current >= dayHigh * 0.95) {
                score -= 10;
                rationale.add("Price is trading near the day's high, indicating resistance.");
            }
        }

        // ── 2. Expert Consensus ───────────────────────────────────────────────

        if (!ratings.isEmpty()) {
            int expertScore = 0;
            for (ExpertRating r : ratings) {
                switch (r.getRating().toLowerCase()) {
                    case "strong buy":  expertScore += 20; break;
                    case "buy":         expertScore += 10; break;
                    case "sell":        expertScore -= 10; break;
                    case "strong sell": expertScore -= 20; break;
                }
            }
            score += expertScore / ratings.size();
            rationale.add("Expert consensus modifier applied based on " + ratings.size() + " ratings.");
        }

        // ── 3. User Personalization (pre-fetched, zero extra DB calls) ────────

        if (personalized) {
            UserProfile profile = ctx.profile();
            if (profile != null) {
                if ("Low".equalsIgnoreCase(profile.getRiskProfile())) {
                    if (fundamentals != null && fundamentals.getMarketCap() > 1_000_000_000) {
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

                Double divYield = (stock.getDividendYield() != null) ? stock.getDividendYield()
                        : (fundamentals != null ? fundamentals.getDividendYield() : null);
                if ("Dividends".equalsIgnoreCase(profile.getInvestmentGoals()) && divYield != null && divYield > 3.0) {
                    score += 10;
                    rationale.add("Attractive dividend yield (>3%). Currently at " + String.format("%.2f", divYield) + "%.");
                }
            }

            Double eps = (stock.getEps() != null) ? stock.getEps()
                    : (fundamentals != null ? fundamentals.getEps() : null);
            if (eps != null) {
                if (eps > 10.0) {
                    score += 15;
                    rationale.add("Strong positive Earnings Per Share (EPS: " + String.format("%.2f", eps) + ") demonstrates robust profitability.");
                } else if (eps < 0) {
                    score -= 20;
                    rationale.add("Negative EPS indicates recent localized unprofitability.");
                }
            }

            Double bookValue = (stock.getBookValue() != null && stock.getBookValue() > 0) ? stock.getBookValue()
                    : (fundamentals != null ? fundamentals.getBookValue() : null);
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
                if (stock.getVolume() > 5_000_000L) {
                    score += 5;
                    rationale.add("High daily trading volume (" + (stock.getVolume() / 1_000_000) + "M) ensures excellent market liquidity.");
                } else if (stock.getVolume() < 500_000L) {
                    score -= 5;
                    rationale.add("Lower trading volume means possible spread variations in liquidity.");
                }
            }

            // Portfolio Diversification — from pre-fetched holdings
            List<Holding> holdings = ctx.holdings();
            if (!holdings.isEmpty()) {
                ownsStock = holdings.stream().anyMatch(h -> h.getStock().getSymbol().equals(symbol));
                if (ownsStock) {
                    score += 5;
                    rationale.add("You already hold this core asset.");
                } else if (stock.getCategory() != null) {
                    long sameCategoryCount = holdings.stream()
                            .filter(h -> h.getStock().getCategory() != null
                                    && h.getStock().getCategory().getId().equals(stock.getCategory().getId()))
                            .count();
                    if ((double) sameCategoryCount / holdings.size() > 0.4) {
                        score -= 15;
                        rationale.add("Your portfolio is heavily concentrated in the " + stock.getCategory().getName() + " sector.");
                    } else {
                        score += 5;
                        rationale.add("Adds category diversification to your portfolio.");
                    }
                }
            }

            // Watchlist Boost — from pre-fetched watchlists
            boolean inWatchlist = ctx.watchlists().stream()
                    .anyMatch(w -> w.getStocks().stream().anyMatch(s -> s.getSymbol().equals(symbol)));
            if (inWatchlist) {
                score += 10;
                rationale.add("Stock is in your Watchlist! Increased conviction.");
            }

            if ((peRatio == null || peRatio == 0.0) && (eps == null || eps == 0.0)) {
                rationale.add("Note: Detailed fundamental metrics are currently awaiting a refresh from the live exchange stream.");
            }
        }

        // ── 4. Determine Action ───────────────────────────────────────────────

        String action;
        if      (score >= 80) action = "STRONG BUY";
        else if (score >= 60) action = "BUY";
        else if (score >= 40) action = ownsStock ? "HOLD" : "NEUTRAL";
        else if (score >= 20) action = "SELL";
        else                  action = "STRONG SELL";

        StockRecommendation rec = new StockRecommendation(
                symbol, category, action, Math.min(100, Math.max(0, score)), rationale, personalized);

        if (stock.getCurrentPrice() != null && stock.getCurrentPrice() > 0) {
            rec.setCurrentPrice(stock.getCurrentPrice());
        }
        return rec;
    }

    // ── Value object carrying pre-fetched user context ────────────────────────

    private record RecommendationContext(
            String userId,
            UserProfile profile,
            List<Holding> holdings,
            List<Watchlist> watchlists
    ) {}
}
