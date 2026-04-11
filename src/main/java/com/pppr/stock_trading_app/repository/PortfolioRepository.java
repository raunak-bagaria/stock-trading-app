package com.pppr.stock_trading_app.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.pppr.stock_trading_app.model.Portfolio;

import java.util.Optional;

@Repository
public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {
    Optional<Portfolio> findByPortfolioId(String portfolioId);
    Optional<Portfolio> findByInvestor_Id(Long investorId);
    Optional<Portfolio> findByInvestor_UserId(String userId);
}
