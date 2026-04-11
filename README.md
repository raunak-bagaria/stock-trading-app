Stock Trading App


## Design Patterns & Principles Applied
- **MVC Architecture**: Code is decoupled into `Controller`, `Service`, `Repository`, and `Model` layers.
- **Factory Pattern**: See `UserFactory.java` for the dynamic instantiation of `Investor`, `Expert`, or `GuestUser`.
- **Singleton Pattern**: See `StockDataAPIService.java` — ensuring a single RestTemplate instance handles all external API interactions.
- **Creator GRASP Principle**: `AuthenticationService.java` delegates the creation of associated properties (`Portfolio`, `UserProfile`, `Settings`) to the user registration flow.
- **Single Responsibility Principle (SRP)**: Clean code segregation per domain concept (e.g., `OrderService` only handles orders).

---

## Setup & Installation

### Prerequisites
- JDK 17 or higher
- Maven (Embedded wrapper available)

### 1. Set Up Environment Variables

Copy the example environment file to create your own configuration:
```bash
cp .env.example .env
```
Edit the `.env` file and replace the placeholders with your actual Supabase PostgreSQL connection details:
```properties
DB_URL=jdbc:postgresql://<POOLER-HOST>:5432/postgres?sslmode=require
DB_USERNAME=postgres.<YOUR-PROJECT-REF>
DB_PASSWORD=<YOUR-DB-PASSWORD>
```

### 2. Build the Project
Use the included Maven wrapper to install dependencies and compile the project:
```bash
./mvnw clean install
```

### 3. Run the Application
Start the Spring Boot server:
```bash
./mvnw spring-boot:run
```

*(Note: Data seeding happens automatically on the first run. The `DataInitializer` will automatically populate the database with default Sector categories and 6 Indian blue-chip stocks if the tables are empty).*

### 4. Access the Application
Open your web browser and navigate to:
```
http://localhost:8080
```

---

## Core API Endpoints

### Authentication
- `POST /api/auth/register` - Create a new account
- `POST /api/auth/login` - Authenticate and receive a session token
- `POST /api/auth/logout` - Invalidate active session

### Market & Stocks
- `GET /api/stocks` - List all seeded stocks
- `GET /api/stocks/search?q=` - Search for a specific stock
- `GET /api/stocks/live/{symbol}` - Fetch live metrics from the Indian Stock Market API

### Trading & Portfolios
- `POST /api/orders` - Place a BUY/SELL order
- `GET /api/portfolio` - Get holding calculations & portfolio P&L
- `GET /api/watchlists` - Get the user's active watchlists