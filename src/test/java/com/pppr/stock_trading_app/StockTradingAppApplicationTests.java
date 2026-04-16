package com.pppr.stock_trading_app;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Integration smoke test — verifies the Spring ApplicationContext loads cleanly.
 *
 * The "test" profile activates src/test/resources/application.properties which:
 *   - swaps PostgreSQL for an in-memory H2 database
 *   - suppresses DataInitializer (external API seeding) via @Profile("!test")
 */
@SpringBootTest
@ActiveProfiles("test")
class StockTradingAppApplicationTests {

	@Test
	void contextLoads() {
	}

}
