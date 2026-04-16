-- Users (base table for JOINED inheritance)
CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    user_id         VARCHAR(36) UNIQUE NOT NULL,  -- UUID
    email           VARCHAR(255) UNIQUE NOT NULL,
    password        VARCHAR(255) NOT NULL,
    phone_number    VARCHAR(20),
    name            VARCHAR(255),
    user_type       VARCHAR(20) NOT NULL,  -- discriminator: INVESTOR, EXPERT, GUEST
    created_at      TIMESTAMP DEFAULT NOW()
);

-- Investors (extends users via JOINED)
CREATE TABLE investors (
    id              BIGINT PRIMARY KEY REFERENCES users(id),
    kyc_status      BOOLEAN DEFAULT FALSE,
    portfolio_id    VARCHAR(36),
    bank_details    VARCHAR(500)
);

-- Experts (extends users via JOINED)
CREATE TABLE experts (
    id              BIGINT PRIMARY KEY REFERENCES users(id),
    industry_focus  VARCHAR(100),
    credentials     VARCHAR(255)
);

-- User Profiles
CREATE TABLE user_profiles (
    id                BIGSERIAL PRIMARY KEY,
    profile_id        VARCHAR(36) UNIQUE,
    user_id           BIGINT REFERENCES users(id),
    full_name         VARCHAR(255),
    address           TEXT,
    date_of_birth     DATE,
    profile_picture   VARCHAR(500),
    investment_goals  TEXT,
    risk_profile      VARCHAR(50)
);

-- Settings
CREATE TABLE settings (
    id              BIGSERIAL PRIMARY KEY,
    settings_id     VARCHAR(36) UNIQUE,
    user_id         BIGINT REFERENCES users(id),
    theme           VARCHAR(20) DEFAULT 'dark',
    notifications   BOOLEAN DEFAULT TRUE,
    language        VARCHAR(10) DEFAULT 'en',
    currency        VARCHAR(5) DEFAULT 'INR'
);

-- Categories
CREATE TABLE categories (
    id              BIGSERIAL PRIMARY KEY,
    category_id     VARCHAR(36) UNIQUE,
    name            VARCHAR(100) NOT NULL,
    description     TEXT,
    type            VARCHAR(50)
);

-- Stocks
CREATE TABLE stocks (
    id              BIGSERIAL PRIMARY KEY,
    stock_id        VARCHAR(36) UNIQUE,
    symbol          VARCHAR(20) NOT NULL,
    name            VARCHAR(255),
    current_price   DOUBLE PRECISION,
    previous_close  DOUBLE PRECISION,
    volume          BIGINT,
    market_cap      DOUBLE PRECISION,
    category_id     BIGINT REFERENCES categories(id)
);

-- Market Indices
CREATE TABLE market_indices (
    id                  BIGSERIAL PRIMARY KEY,
    index_id            VARCHAR(36) UNIQUE,
    index_name          VARCHAR(100),
    current_value       DOUBLE PRECISION,
    change              DOUBLE PRECISION,
    change_percentage   DOUBLE PRECISION,
    timestamp           TIMESTAMP DEFAULT NOW()
);

-- Portfolios
CREATE TABLE portfolios (
    id                  BIGSERIAL PRIMARY KEY,
    portfolio_id        VARCHAR(36) UNIQUE,
    user_id             BIGINT REFERENCES users(id),
    total_value         DOUBLE PRECISION DEFAULT 0,
    invested_value      DOUBLE PRECISION DEFAULT 0,
    total_returns       DOUBLE PRECISION DEFAULT 0,
    return_percentage   DOUBLE PRECISION DEFAULT 0.
    realized_pnl        DOUBLE PRECISION NULL DEFAULT 0.0,
);

-- Watchlists
CREATE TABLE watchlists (
    id              BIGSERIAL PRIMARY KEY,
    watchlist_id    VARCHAR(36) UNIQUE,
    user_id         BIGINT REFERENCES users(id),
    name            VARCHAR(100),
    created_at      TIMESTAMP DEFAULT NOW()
);

-- Watchlist ↔ Stock (join table for M:N)
CREATE TABLE watchlist_stocks (
    watchlist_id    BIGINT REFERENCES watchlists(id),
    stock_id        BIGINT REFERENCES stocks(id),
    PRIMARY KEY (watchlist_id, stock_id)
);

-- Orders
CREATE TABLE orders (
    id              BIGSERIAL PRIMARY KEY,
    order_id        VARCHAR(36) UNIQUE,
    user_id         BIGINT REFERENCES users(id),
    stock_id        BIGINT REFERENCES stocks(id),
    order_type      VARCHAR(10),   -- BUY / SELL
    quantity        INTEGER,
    price           DOUBLE PRECISION,
    status          VARCHAR(20),   -- PENDING, COMPLETED, CANCELLED
    timestamp       TIMESTAMP DEFAULT NOW()
);

-- Payments
CREATE TABLE payments (
    id              BIGSERIAL PRIMARY KEY,
    payment_id      VARCHAR(36) UNIQUE,
    user_id         BIGINT REFERENCES users(id),
    amount          DOUBLE PRECISION,
    payment_method  VARCHAR(50),
    status          VARCHAR(20),
    timestamp       TIMESTAMP DEFAULT NOW()
);

-- Expert Ratings
CREATE TABLE expert_ratings (
    id              BIGSERIAL PRIMARY KEY,
    rating_id       VARCHAR(36) UNIQUE,
    stock_id        BIGINT REFERENCES stocks(id),
    user_id         BIGINT REFERENCES users(id),  -- the Expert
    rating          VARCHAR(50),
    target_price    DOUBLE PRECISION,
    timestamp       TIMESTAMP DEFAULT NOW()
);

-- Guest Users (extends users via JOINED)
CREATE TABLE IF NOT EXISTS guest_users (
    id              BIGINT PRIMARY KEY REFERENCES users(id)
);

-- Holdings (stock positions within a portfolio)
CREATE TABLE IF NOT EXISTS holdings (
    id              BIGSERIAL PRIMARY KEY,
    holding_id      VARCHAR(36) UNIQUE,
    portfolio_id    BIGINT REFERENCES portfolios(id),
    stock_id        BIGINT REFERENCES stocks(id),
    quantity        INTEGER,
    avg_buy_price   DOUBLE PRECISION
);