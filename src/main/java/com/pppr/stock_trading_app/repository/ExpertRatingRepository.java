package com.pppr.stock_trading_app.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.pppr.stock_trading_app.model.ExpertRating;

import java.util.List;

@Repository
public interface ExpertRatingRepository extends JpaRepository<ExpertRating, Long> {
    List<ExpertRating> findByStock_Id(Long stockId);
    List<ExpertRating> findByAnalyst_Id(Long expertId);
    /** Bulk fetch — replaces N individual findByStock_Id calls with one IN query. */
    List<ExpertRating> findByStock_IdIn(List<Long> stockIds);
}
