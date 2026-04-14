package com.pppr.stock_trading_app.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.pppr.stock_trading_app.model.MarketIndex;

import java.util.Optional;

@Repository
public interface MarketIndexRepository extends JpaRepository<MarketIndex, Long> {

    /**
     * Looks up a cached market index by its display name (e.g. "S&P 500").
     * Spring Data JPA auto-generates the query from the method name.
     */
    Optional<MarketIndex> findByIndexName(String indexName);
}
