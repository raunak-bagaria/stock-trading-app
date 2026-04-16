package com.pppr.stock_trading_app.controller;

import com.pppr.stock_trading_app.model.MarketIndex;
import com.pppr.stock_trading_app.service.MarketIndexService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/indices")
public class MarketIndexController {

    @Autowired
    private MarketIndexService marketIndexService;

    @GetMapping
    public ResponseEntity<List<MarketIndex>> getIndices() {
        return ResponseEntity.ok(marketIndexService.getLiveIndices());
    }
}
