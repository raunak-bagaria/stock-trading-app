package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.Order;
import com.pppr.stock_trading_app.service.AuthenticationService;
import com.pppr.stock_trading_app.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private AuthenticationService authService;

    @PostMapping
    public ResponseEntity<?> placeOrder(
            @RequestHeader("Authorization") String token,
            @RequestBody Map<String, Object> request) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        try {
            Order order = orderService.placeOrder(
                userId,
                (String) request.get("symbol"),
                (String) request.get("orderType"),
                ((Number) request.get("quantity")).intValue()
            );
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<?> getOrders(@RequestHeader("Authorization") String token) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(orderService.getOrdersByUser(userId));
    }

    @DeleteMapping("/{orderId}")
    public ResponseEntity<?> cancelOrder(
            @RequestHeader("Authorization") String token,
            @PathVariable String orderId) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        boolean cancelled = orderService.cancelOrder(orderId);
        return cancelled
            ? ResponseEntity.ok(Map.of("message", "Order cancelled"))
            : ResponseEntity.badRequest().body(Map.of("error", "Cannot cancel order"));
    }
}
