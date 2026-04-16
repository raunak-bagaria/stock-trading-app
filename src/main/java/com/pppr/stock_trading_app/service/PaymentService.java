package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.Payment;
import com.pppr.stock_trading_app.model.Investor;
import com.pppr.stock_trading_app.repository.PaymentRepository;
import com.pppr.stock_trading_app.repository.InvestorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Payment service — STUB implementation.
 * Always returns success for processPayment/verifyPayment.
 */
@Service
public class PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private InvestorRepository investorRepository;

    public Payment processPayment(String userId, double amount, String paymentMethod) {
        Investor investor = investorRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Investor not found"));

        Payment payment = new Payment();
        payment.setInvestor(investor);
        payment.setAmount(amount);
        payment.setPaymentMethod(paymentMethod);
        payment.processPayment(); // Stub — always succeeds
        return paymentRepository.save(payment);
    }

    public List<Payment> getPaymentsByUser(String userId) {
        return paymentRepository.findByInvestor_UserId(userId);
    }

    public boolean refundPayment(String paymentId) {
        return paymentRepository.findByPaymentId(paymentId)
                .map(payment -> {
                    boolean refunded = payment.refundPayment();
                    if (refunded) paymentRepository.save(payment);
                    return refunded;
                }).orElse(false);
    }
}
