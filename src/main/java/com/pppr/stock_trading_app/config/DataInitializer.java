package com.pppr.stock_trading_app.config;

import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.repository.StockRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner loadData(StockRepository stockRepository) {
        return args -> {
            if (stockRepository.count() == 0) {
                Stock aapl = new Stock();
                aapl.setSymbol("AAPL");
                aapl.setCompanyName("Apple Inc.");
                aapl.setCurrentPrice(175.40);
                aapl.setPreviousClose(170.10);
                aapl.setVolume(52000000L);
                aapl.setMarketCap(3000000000000.0);
                aapl.setSector("Technology");

                Stock tsla = new Stock();
                tsla.setSymbol("TSLA");
                tsla.setCompanyName("Tesla Inc.");
                tsla.setCurrentPrice(202.85);
                tsla.setPreviousClose(210.50);
                tsla.setVolume(85000000L);
                tsla.setSector("Consumer Cyclical");

                Stock msft = new Stock();
                msft.setSymbol("MSFT");
                msft.setCompanyName("Microsoft Corp.");
                msft.setCurrentPrice(405.12);
                msft.setPreviousClose(400.00);
                msft.setVolume(22000000L);
                msft.setSector("Technology");

                Stock nvda = new Stock();
                nvda.setSymbol("NVDA");
                nvda.setCompanyName("NVIDIA Corp.");
                nvda.setCurrentPrice(850.50);
                nvda.setPreviousClose(820.20);
                nvda.setVolume(45000000L);
                nvda.setSector("Technology");

                stockRepository.saveAll(Arrays.asList(aapl, tsla, msft, nvda));
                System.out.println("✅ Initial Stock Market Data Loaded into H2 Database!");
            }
        };
    }
}
