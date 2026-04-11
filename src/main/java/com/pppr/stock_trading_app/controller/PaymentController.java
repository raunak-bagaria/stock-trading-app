package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.service.AuthenticationService;
import com.pppr.stock_trading_app.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private AuthenticationService authService;

    @PostMapping
    public ResponseEntity<?> processPayment(
            @RequestHeader("Authorization") String token,
            @RequestBody Map<String, Object> request) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        return ResponseEntity.ok(paymentService.processPayment(
            userId,
            ((Number) request.get("amount")).doubleValue(),
            (String) request.get("paymentMethod")
        ));
    }

    @GetMapping
    public ResponseEntity<?> getPayments(@RequestHeader("Authorization") String token) {
        String userId = authService.validateToken(token);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(paymentService.getPaymentsByUser(userId));
    }
}
