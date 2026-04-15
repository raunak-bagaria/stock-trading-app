package com.pppr.stock_trading_app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync
@EnableScheduling
public class StockTradingAppApplication {

	public static void main(String[] args) {
		SpringApplication.run(StockTradingAppApplication.class, args);
	}

	// 1. Define the dedicated thread pool for the heartbeat
    @Bean(name = "heartbeatTaskExecutor")
    public Executor heartbeatTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1); // Only 1 thread needed for the circular loop
        executor.setMaxPoolSize(2);  // Small buffer
        executor.setQueueCapacity(10);
        executor.setThreadNamePrefix("StockHeartbeat-");
        executor.initialize();
        return executor;
    }

    // 2. Trigger the service after startup
    @Bean
    CommandLineRunner startApp(StockService stockService) {
        return args -> {
            // This will now use the "heartbeatTaskExecutor" defined above
            stockService.startHeartbeat();
        };
    }

}
