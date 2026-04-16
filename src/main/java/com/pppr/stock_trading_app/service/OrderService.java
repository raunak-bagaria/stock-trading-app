package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.repository.*;
import com.pppr.stock_trading_app.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Single Responsibility: handles all order-related business logic.
 * Creator GRASP: OrderService creates Order instances.
 */
@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private InvestorRepository investorRepository;

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private PortfolioRepository portfolioRepository;

    /**
     * Place a new order (Creator GRASP — this service creates Order instances).
     */
    public Order placeOrder(String userId, String symbol, String orderType, int quantity) {
        Investor investor = investorRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Investor not found: " + userId));

        Stock stock = stockRepository.findBySymbol(symbol)
                .orElseThrow(() -> new ResourceNotFoundException("Stock not found: " + symbol));

        // Validation for SELL orders to ensure the user owns the stock and has sufficient quantity
        if ("SELL".equalsIgnoreCase(orderType)) {
            Portfolio portfolio = portfolioRepository.findByInvestor_Id(investor.getId())
                    .orElseThrow(() -> new IllegalArgumentException("You do not own any stocks (No portfolio found)."));
            
            Holding holding = holdingRepository.findByPortfolio_IdAndStock_Id(portfolio.getId(), stock.getId())
                    .orElseThrow(() -> new IllegalArgumentException("You do not own any shares of " + symbol + " to sell."));
            
            if (holding.getQuantity() < quantity) {
                throw new IllegalArgumentException("Insufficient shares. You only own " + holding.getQuantity() + " shares of " + symbol + ".");
            }
        }

        // Creator: OrderService creates Order using Builder
        Order order = new Order.Builder()
                .investor(investor)
                .stock(stock)
                .orderType(orderType.toUpperCase())
                .quantity(quantity)
                .price(stock.getCurrentPrice())
                .status("COMPLETED")
                .timestamp(LocalDateTime.now())
                .build();

        Order savedOrder = orderRepository.save(order);

        // Update holdings
        updateHoldings(investor, stock, orderType.toUpperCase(), quantity, stock.getCurrentPrice());

        return savedOrder;
    }

    public Optional<Order> getOrder(String orderId) {
        return orderRepository.findByOrderId(orderId);
    }

    public List<Order> getOrdersByUser(String userId) {
        return orderRepository.findByInvestor_UserId(userId);
    }

    public boolean cancelOrder(String orderId) {
        Optional<Order> optOrder = orderRepository.findByOrderId(orderId);
        if (optOrder.isPresent()) {
            Order order = optOrder.get();
            boolean cancelled = order.cancelOrder();
            if (cancelled) {
                orderRepository.save(order);
            }
            return cancelled;
        }
        return false;
    }

    /**
     * Update portfolio holdings after a trade.
     */
    private void updateHoldings(Investor investor, Stock stock, String orderType, int quantity, double price) {
        Portfolio portfolio = portfolioRepository.findByInvestor_Id(investor.getId())
                .orElse(null);
        if (portfolio == null) return;

        Optional<Holding> optHolding = holdingRepository.findByPortfolio_IdAndStock_Id(portfolio.getId(), stock.getId());

        if ("BUY".equals(orderType)) {
            Holding holding;
            if (optHolding.isPresent()) {
                holding = optHolding.get();
                int newQty = holding.getQuantity() + quantity;
                double newAvg = ((holding.getAvgBuyPrice() * holding.getQuantity()) + (price * quantity)) / newQty;
                holding.setQuantity(newQty);
                holding.setAvgBuyPrice(newAvg);
            } else {
                holding = new Holding();
                holding.setPortfolio(portfolio);
                holding.setStock(stock);
                holding.setQuantity(quantity);
                holding.setAvgBuyPrice(price);
            }
            holdingRepository.save(holding);
        } else if ("SELL".equals(orderType) && optHolding.isPresent()) {
            Holding holding = optHolding.get();
            int newQty = holding.getQuantity() - quantity;
            
            // Calculate Realized PnL
            double profit = (price - holding.getAvgBuyPrice()) * quantity;
            if (portfolio.getRealizedPnl() == null) portfolio.setRealizedPnl(0.0);
            portfolio.setRealizedPnl(portfolio.getRealizedPnl() + profit);

            if (newQty <= 0) {
                holdingRepository.delete(holding);
            } else {
                holding.setQuantity(newQty);
                holdingRepository.save(holding);
            }
        }

        portfolioRepository.save(portfolio);
    }
}
