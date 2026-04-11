package com.pppr.stock_trading_app.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.pppr.stock_trading_app.model.Watchlist;

import java.util.List;
import java.util.Optional;

@Repository
public interface WatchlistRepository extends JpaRepository<Watchlist, Long> {
    Optional<Watchlist> findByWatchlistId(String watchlistId);
    List<Watchlist> findByInvestor_UserId(String userId);
}
