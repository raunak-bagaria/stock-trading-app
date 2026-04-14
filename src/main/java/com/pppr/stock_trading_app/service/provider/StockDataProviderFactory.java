package com.pppr.stock_trading_app.service.provider;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class StockDataProviderFactory {

    private final Map<String, StockMarketDataProvider> providers;

    public StockDataProviderFactory(List<StockMarketDataProvider> providers) {
        this.providers = providers.stream().collect(Collectors.toMap(
                p -> p.getName().toLowerCase(),
                Function.identity()
        ));
    }

    public Optional<StockMarketDataProvider> getProvider(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(providers.get(name.toLowerCase()));
    }
}
