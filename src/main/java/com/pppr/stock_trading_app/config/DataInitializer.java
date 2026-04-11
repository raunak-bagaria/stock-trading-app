package com.pppr.stock_trading_app.config;

import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.model.Category;
import com.pppr.stock_trading_app.repository.StockRepository;
import com.pppr.stock_trading_app.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner loadData(StockRepository stockRepository, CategoryRepository categoryRepository) {
        return args -> {
            // Seed categories if empty
            if (categoryRepository.count() == 0) {
                Category tech = new Category();
                tech.setName("Technology");
                tech.setDescription("IT, Software, and Technology companies");
                tech.setType("Sector");

                Category energy = new Category();
                energy.setName("Energy");
                energy.setDescription("Oil, Gas, and Energy companies");
                energy.setType("Sector");

                Category finance = new Category();
                finance.setName("Financial Services");
                finance.setDescription("Banks, Insurance, and Financial companies");
                finance.setType("Sector");

                Category consumer = new Category();
                consumer.setName("Consumer Defensive");
                consumer.setDescription("FMCG and Consumer goods companies");
                consumer.setType("Sector");

                categoryRepository.saveAll(Arrays.asList(tech, energy, finance, consumer));
                System.out.println("✅ Categories seeded!");
            }

            // Seed Indian stocks if empty
            if (stockRepository.count() == 0) {
                Category tech = categoryRepository.findByName("Technology").orElse(null);
                Category energy = categoryRepository.findByName("Energy").orElse(null);
                Category finance = categoryRepository.findByName("Financial Services").orElse(null);
                Category consumer = categoryRepository.findByName("Consumer Defensive").orElse(null);

                Stock tcs = new Stock();
                tcs.setSymbol("TCS");
                tcs.setName("Tata Consultancy Services Limited");
                tcs.setCurrentPrice(3456.75);
                tcs.setPreviousClose(3469.25);
                tcs.setVolume(1234567L);
                tcs.setMarketCap(12678945000000.0);
                tcs.setCategory(tech);

                Stock infy = new Stock();
                infy.setSymbol("INFY");
                infy.setName("Infosys Limited");
                infy.setCurrentPrice(1567.80);
                infy.setPreviousClose(1558.90);
                infy.setVolume(34567890L);
                infy.setMarketCap(6543210000000.0);
                infy.setCategory(tech);

                Stock reliance = new Stock();
                reliance.setSymbol("RELIANCE");
                reliance.setName("Reliance Industries Limited");
                reliance.setCurrentPrice(2456.75);
                reliance.setPreviousClose(2444.45);
                reliance.setVolume(8234567L);
                reliance.setMarketCap(16645678900000.0);
                reliance.setCategory(energy);

                Stock hdfc = new Stock();
                hdfc.setSymbol("HDFCBANK");
                hdfc.setName("HDFC Bank Limited");
                hdfc.setCurrentPrice(1645.75);
                hdfc.setPreviousClose(1651.00);
                hdfc.setVolume(5678901L);
                hdfc.setMarketCap(12456789000000.0);
                hdfc.setCategory(finance);

                Stock itc = new Stock();
                itc.setSymbol("ITC");
                itc.setName("ITC Limited");
                itc.setCurrentPrice(445.50);
                itc.setPreviousClose(443.20);
                itc.setVolume(52345670L);
                itc.setMarketCap(5567894500000.0);
                itc.setCategory(consumer);

                Stock nvda = new Stock();
                nvda.setSymbol("WIPRO");
                nvda.setName("Wipro Limited");
                nvda.setCurrentPrice(485.30);
                nvda.setPreviousClose(480.15);
                nvda.setVolume(12340000L);
                nvda.setMarketCap(2650000000000.0);
                nvda.setCategory(tech);

                stockRepository.saveAll(Arrays.asList(tcs, infy, reliance, hdfc, itc, nvda));
                System.out.println("✅ Indian Stock Market Data seeded into Supabase!");
            }
        };
    }
}
