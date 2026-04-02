package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.Order;
import com.pppr.stock_trading_app.model.Stock;
import com.pppr.stock_trading_app.repository.OrderRepository;
import com.pppr.stock_trading_app.repository.StockRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
@RestController
@RequestMapping("/api")
public class TradingController {

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private OrderRepository orderRepository;

    @GetMapping("/stocks")
    public List<Stock> getAllStocks() {
        return stockRepository.findAll();
    }

    @PostMapping("/orders")
    public ResponseEntity<?> placeOrder(@RequestBody OrderRequest request) {
        Stock stock = stockRepository.findById(request.getSymbol()).orElse(null);
        if (stock == null) {
            return ResponseEntity.badRequest().body("Stock not found");
        }

        Order order = new Order();
        order.setUserId("demo-user");
        order.setStock(stock); 
        order.setOrderType(request.getAction());
        order.setQuantity(request.getQuantity());
        order.setPriceAtOrder(stock.getCurrentPrice());
        order.setOrderTime(LocalDateTime.now());
        order.setStatus("COMPLETED");

        Order savedOrder = orderRepository.save(order);
        return ResponseEntity.ok(savedOrder);
    }

    public static class OrderRequest {
        private String symbol;
        private String action;
        private int quantity;

        public String getSymbol() { return symbol; }
        public void setSymbol(String symbol) { this.symbol = symbol; }

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }

        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
    }
}
