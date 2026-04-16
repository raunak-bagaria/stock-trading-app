package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.MarketIndex;
import com.pppr.stock_trading_app.repository.MarketIndexRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service handling Global Market Indices.
 * Implements Creator GRASP Principle by instantiating MarketIndex objects,
 * Single Responsibility Principle (exclusively handles Index mapping and
 * caching),
 * and Singleton Pattern (managed as Spring @Service bean).
 */
@Service
public class MarketIndexService {

    @Autowired
    private MarketIndexRepository marketIndexRepository;

    @Autowired
    private StockDataAPIService stockDataAPIService;

    // We map global index names to hard ETF proxies that exist predictably
    // on AlphaVantage's standard tier without premium symbols.
    private final Map<String, String> INDEX_PROXIES = Map.of(
            "S&P 500", "SPY",
            "NASDAQ", "QQQ",
            "Dow Jones", "DIA",
            "Nifty 50", "^NSEI",
            "Sensex", "^BSESN");

    /**
     * Polls the API for the proxy ETFs representing global market indices
     * and maps them internally as a real MarketIndex object.
     */
    public List<MarketIndex> getLiveIndices() {
        List<MarketIndex> currentIndices = new ArrayList<>();

        for (Map.Entry<String, String> entry : INDEX_PROXIES.entrySet()) {
            String indexName = entry.getKey();
            String proxySymbol = entry.getValue();

            // Try resolving cached index or initialize new
            MarketIndex marketIndex = marketIndexRepository.findByIndexName(indexName)
                    .orElseGet(() -> {
                        MarketIndex init = new MarketIndex();
                        init.setIndexName(indexName);
                        // Sensible defaults in case rate limited straight away
                        init.setCurrentValue(0.0);
                        init.setChange(0.0);
                        init.setChangePercentage(0.0);
                        return init;
                    });

            Map<String, Object> quoteData = stockDataAPIService.fetchQuote(proxySymbol);

            if (quoteData != null && "success".equals(quoteData.get("status"))) {
                double lastPrice = toDouble(quoteData.get("last_price"));
                double prevClose = toDouble(quoteData.get("previous_close"));

                if (lastPrice > 0) {
                    marketIndex.setCurrentValue(lastPrice);
                    double change = lastPrice - prevClose;
                    marketIndex.setChange(change);
                    marketIndex.setChangePercentage((change / prevClose) * 100);
                    marketIndex.setTimestamp(LocalDateTime.now());
                }

                // Cache it so if rate-limited on next request, we have the last known value
                marketIndexRepository.save(marketIndex);
            }

            // Only add if it's not a complete zero placeholder
            if (marketIndex.getCurrentValue() != null && marketIndex.getCurrentValue() > 0) {
                currentIndices.add(marketIndex);
            }
        }

        return currentIndices;
    }

    private double toDouble(Object val) {
        if (val == null)
            return 0.0;
        if (val instanceof Number)
            return ((Number) val).doubleValue();
        try {
            return Double.parseDouble(val.toString());
        } catch (Exception e) {
            return 0.0;
        }
    }
}
