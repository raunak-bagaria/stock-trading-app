package com.pppr.stock_trading_app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableAsync
@EnableScheduling
@EnableCaching
public class StockTradingAppApplication {

	public static void main(String[] args) {
		SpringApplication.run(StockTradingAppApplication.class, args);
	}

}
