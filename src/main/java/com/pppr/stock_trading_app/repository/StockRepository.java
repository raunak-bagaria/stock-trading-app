package com.pppr.stock_trading_app.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.pppr.stock_trading_app.model.Stock;

import java.util.List;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<Stock, Long> {
    Optional<Stock> findBySymbol(String symbol);
    Optional<Stock> findByStockId(String stockId);
    List<Stock> findByCategory_Id(Long categoryId);
    List<Stock> findByNameContainingIgnoreCaseOrSymbolContainingIgnoreCase(String name, String symbol);

    /**
     * Fetches all stocks along with their associated Category in one query.
     * The JOIN FETCH avoids lazy-loading N+1 issues when the category is accessed.
     */
    @Query("SELECT s FROM Stock s LEFT JOIN FETCH s.category")
    List<Stock> findAllWithCategory();
}
