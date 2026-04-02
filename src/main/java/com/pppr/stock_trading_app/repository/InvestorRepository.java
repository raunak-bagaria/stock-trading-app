package com.pppr.stock_trading_app.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.pppr.stock_trading_app.model.Investor;

@Repository
public interface InvestorRepository extends JpaRepository<Investor, Long> {
    // Spring will automatically implement basic CRUD here!
}