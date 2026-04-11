package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Single Responsibility: aggregates data for dashboard overview.
 */
@Service
public class DashboardService {

    @Autowired
    private PortfolioService portfolioService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private WatchlistService watchlistService;

    @Autowired
    private StockService stockService;

    public Map<String, Object> getDashboardOverview(String userId) {
        Map<String, Object> dashboard = new HashMap<>();

        // Portfolio summary
        portfolioService.getPortfolioByUserId(userId).ifPresent(portfolio -> {
            portfolio = portfolioService.calculatePerformance(portfolio);
            dashboard.put("portfolio", portfolio);
            dashboard.put("holdings", portfolioService.getHoldings(portfolio.getId()));
        });

        // Recent orders
        List<Order> recentOrders = orderService.getOrdersByUser(userId);
        dashboard.put("recentOrders", recentOrders.size() > 5 ? recentOrders.subList(0, 5) : recentOrders);

        // Watchlists
        dashboard.put("watchlists", watchlistService.getWatchlistsByUser(userId));

        // Market stocks
        dashboard.put("marketStocks", stockService.getAllStocks());

        return dashboard;
    }
}
