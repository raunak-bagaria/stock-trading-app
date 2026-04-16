# Stock Trading App Architecture & Design Pattern Review

This document summarizes the architectural design, Gang of Four (GoF) design patterns, and SOLID/GRASP principles applied throughout the Stock Trading App repository. It has been updated to reflect recent refactorings.

## 1. Architecture Overview

The application follows a **Layered Architecture** leveraging the Spring Boot framework:
- **Presentation/Controller Layer** (e.g., `OrderController`, `StockController`) handles HTTP REST requests.
- **Service/Business Logic Layer** (e.g., `OrderService`, `StockService`) encapsulates complex business rules.
- **Repository/Data Access Layer** (`OrderRepository`, `StockRepository`) interacts with the database via Spring Data JPA.
- **Model Layer** (`User`, `Order`, `Stock`) contains JPA entities mapping to relational database tables.

This ensures high cohesion and low coupling by isolating database querying from REST request handling.

## 2. Gang of Four (GoF) Design Patterns

### 2.1. Builder Pattern
- **Location:** `model/Order.java` and `service/OrderService.java`
- **Nuance:** Introduced to simplify the complex object creation of the `Order` entity. Instead of making successive `.setX()` calls, `OrderService.placeOrder()` now fluently constructs objects using `new Order.Builder().investor(i).stock(s)...build()`. It guarantees thread-safe, consistent creation of orders.

### 2.2. Factory Method / Factory Pattern
- **Location:** `factory/UserFactory.java` and `service/provider/StockDataProviderFactory.java`
- **Nuance:** 
  - `UserFactory` creates different subtypes of the abstract `User` class (`Investor`, `Expert`, `GuestUser`) during registration based on the string discriminator.
  - `StockDataProviderFactory` instantiates the correct external data provider strategy (AlphaVantage vs YFinance) from a Spring-managed Map based on application configuration.

### 2.3. Strategy Pattern
- **Location:** `service/provider/StockMarketDataProvider.java` (Interface) and `service/StockDataAPIService.java`
- **Nuance:** Defines a common interface for fetching market data. Implementations like `AlphaVantageDataProvider` and `YFinanceDataProvider` provide specific algorithms. `StockDataAPIService` relies on the interface, meaning the active API can be hot-swapped without modifying the core service.

### 2.4. Proxy Pattern
- **Location:** `service/RecommendationCacheProxy.java`
- **Nuance:** Implements the `RecommendationProvider` interface and intercepts calls intended for `RecommendationEngineService` (`realEngine`). It checks a `ConcurrentHashMap` for cached recommendations within a TTL. If a cache miss occurs, it delegates to the real engine and caches the result.

### 2.5. Singleton Pattern
- **Location:** All `@Service`, `@RestController`, and `@Repository` components (e.g., `StockService`).
- **Nuance:** Maintained implicitly via the Spring Framework's IoC container. Ensures only one stateless instance of a service handles requests, greatly optimizing memory footprint across the application.

## 3. SOLID Principles Used

- **Single Responsibility Principle (SRP):**
  - **Example:** `OrderService.java` only processes orders and updates holdings. `WatchlistService.java` only handles watchlist CRUD. They do not parse HTTP requests (delegated to controllers) nor construct raw SQL (delegated to repositories).
- **Open/Closed Principle (OCP):**
  - **Example:** `StockMarketDataProvider` allows the system to support new external APIs (e.g., a future `PolygonDataProvider`) without altering `StockDataAPIService.java` or `StockDataProviderFactory.java`.
- **Liskov Substitution Principle (LSP):**
  - **Example:** `RecommendationCacheProxy` can seamlessly substitute `RecommendationEngineService` because both safely implement `RecommendationProvider`.
- **Dependency Inversion Principle (DIP):**
  - **Example:** High-level modules like `StockService` depend on abstractions (like the `StockRepository` interface or the `StockMarketDataProvider` interface), rather than concrete implementations. Dependencies are `@Autowired` (Inversion of Control).

## 4. GRASP Principles Applied

- **Creator:**
  - `OrderService.java` creates `Order` entities because it has all the necessary initializing data (Investor, Stock, Type, Quantity) to call the `Order.Builder`.
  - `UserFactory.java` is explicitly tasked with creating subclasses of `User`.
- **Information Expert:**
  - The `Portfolio.java` model is responsible for `calculateTotalValue()` because it (conceptually) holds all its `Holding` data.
- **Controller:**
  - `com.pppr.stock_trading_app.controller.*` classes (e.g., `StockController`) act as the facade bridging system operations to UI/API requests.
- **Polymorphism:**
  - Handled cleanly in `User.java` (via JPA `@Inheritance(strategy = InheritanceType.JOINED)`) to allow different table structures for `Investor` and `Expert` while treating them as `User` poly-morphically across the app.
