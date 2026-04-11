package com.pppr.stock_trading_app.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.pppr.stock_trading_app.model.MarketIndex;

@Repository
public interface MarketIndexRepository extends JpaRepository<MarketIndex, Long> {
}
