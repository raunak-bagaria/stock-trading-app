package com.pppr.stock_trading_app.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "guest_users")
@DiscriminatorValue("GUEST")
public class GuestUser extends User {

    public GuestUser() {
        super();
    }

    // Methods from class diagram
    public void viewInitialScreen() {
        // Handled by frontend
    }

    public List<Stock> browseStocks() {
        // Delegated to StockService
        return null;
    }

    public List<MarketIndex> viewMarketIndices() {
        // Delegated to StockDataAPIService
        return null;
    }
}
