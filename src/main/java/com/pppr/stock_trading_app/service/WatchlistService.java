package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.repository.*;
import com.pppr.stock_trading_app.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Single Responsibility: handles watchlist CRUD operations.
 * Creator GRASP: creates Watchlist instances.
 */
@Service
public class WatchlistService {

    @Autowired
    private WatchlistRepository watchlistRepository;

    @Autowired
    private InvestorRepository investorRepository;

    @Autowired
    private StockRepository stockRepository;

    public Watchlist createWatchlist(String userId, String name) {
        Investor investor = investorRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Investor not found: " + userId));

        Watchlist watchlist = new Watchlist();
        watchlist.setName(name);
        watchlist.setInvestor(investor);
        return watchlistRepository.save(watchlist);
    }

    public List<Watchlist> getWatchlistsByUser(String userId) {
        return watchlistRepository.findByInvestor_UserId(userId);
    }

    public Watchlist addStockToWatchlist(String watchlistId, String symbol) {
        Watchlist watchlist = watchlistRepository.findByWatchlistId(watchlistId)
                .orElseThrow(() -> new ResourceNotFoundException("Watchlist not found: " + watchlistId));

        Stock stock = stockRepository.findBySymbol(symbol)
                .orElseThrow(() -> new ResourceNotFoundException("Stock not found: " + symbol));

        watchlist.addStock(stock);
        return watchlistRepository.save(watchlist);
    }

    public Watchlist removeStockFromWatchlist(String watchlistId, String symbol) {
        Watchlist watchlist = watchlistRepository.findByWatchlistId(watchlistId)
                .orElseThrow(() -> new ResourceNotFoundException("Watchlist not found: " + watchlistId));

        Stock stock = stockRepository.findBySymbol(symbol)
                .orElseThrow(() -> new ResourceNotFoundException("Stock not found: " + symbol));

        watchlist.removeStock(stock);
        return watchlistRepository.save(watchlist);
    }

    public void deleteWatchlist(String watchlistId) {
        Watchlist watchlist = watchlistRepository.findByWatchlistId(watchlistId)
                .orElseThrow(() -> new ResourceNotFoundException("Watchlist not found: " + watchlistId));
        watchlistRepository.delete(watchlist);
    }
}
