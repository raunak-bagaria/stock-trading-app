CREATE UNIQUE INDEX idx_stocks_symbol ON stocks(symbol);

-- User Relationship Indexes
CREATE INDEX idx_portfolios_user ON portfolios(user_id);
CREATE INDEX idx_orders_user ON orders(user_id);
CREATE INDEX idx_watchlists_user ON watchlists(user_id);
CREATE INDEX idx_settings_user ON settings(user_id);
CREATE INDEX idx_user_profiles_user ON user_profiles(user_id);

CREATE INDEX idx_holdings_portfolio ON holdings(portfolio_id);

CREATE INDEX idx_expert_ratings_stock ON expert_ratings(stock_id);