# Banking Transaction Processing System

A Java-based banking transaction processing system built with PostgreSQL and JDBC. The project focuses on secure transaction handling, database consistency, idempotency, and concurrent transaction processing. It also includes a basic web-based frontend to interact with banking operations.

## Features

- Customer and bank account management
- Deposit, withdrawal, and fund transfer operations
- Transaction status tracking: SUCCESS, FAILED, REJECTED
- Idempotency to prevent duplicate transaction processing
- Database transaction management and rollback
- Concurrent transaction processing using Java ExecutorService
- CompletableFuture-based asynchronous execution
- Audit logs and failed transaction records
- Custom exception handling
- SQL reports and performance benchmarking
- HikariCP connection pooling for database connectivity
- REST API endpoints for account and transaction operations
- Web-based dashboard for managing transactions and viewing account details

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend development |
| PostgreSQL | Relational database |
| JDBC | Database connectivity |
| HikariCP | Database connection pooling |
| Maven | Dependency management |
| JUnit 5 | Unit and integration testing |
| SLF4J / Logback | Logging |
| HTML | Frontend structure |
| CSS | Frontend styling |
| JavaScript | Frontend functionality |
| Bootstrap 5 | Responsive UI |
| Java HttpServer | REST API |
| IntelliJ IDEA | Development environment |

## Project Structure

```text
BankingTransactionSystem/
│
├── src/
│   ├── main/
│   │   └── java/com/banking/
│   │       ├── api/
│   │       ├── database/
│   │       ├── model/
│   │       ├── dao/
│   │       ├── service/
│   │       └── simulator/
│   │
│   └── test/
│       └── java/com/banking/
│
├── frontend/
│   ├── index.html
│   ├── style.css
│   └── script.js
│
├── Database/
│   ├── schema.sql
│   ├── seed.sql
│   └── reports.sql
│
├── pom.xml
└── README.md
```

## Database Setup

1. Install PostgreSQL.
2. Create a database named `banking_system`.
3. Execute `Database/schema.sql`.
4. Execute `Database/seed.sql`.
5. Configure your database connection using environment variables.

Update the database connection settings with your local PostgreSQL username and password. Do not commit database credentials to GitHub.

## Running the Project

1. Clone the repository:

```bash
git clone https://github.com/heyimtanya/Banking-Transaction-System.git
```

2. Open the project in IntelliJ IDEA.
3. Configure PostgreSQL credentials.
4. Load Maven dependencies.
5. Run `BankingHttpServer.java` to start the backend API.
6. Open `frontend/index.html` in your browser to access the frontend.

Make sure the Java API is running before using the frontend.

## Testing

The project includes tests for:

- Deposit operations
- Withdrawal operations
- Fund transfers
- Insufficient balance validation
- Invalid transaction amounts
- Duplicate transaction IDs
- Concurrent withdrawals
- Concurrent duplicate deposits

**All 8 implemented JUnit tests passed during testing.**

## Performance Benchmark

A performance benchmark was conducted using **50,000 transactions for each worker-thread configuration**, with transactions distributed across four performance-testing accounts.

HikariCP was used for database connection pooling.

### Benchmark Results

| Worker Threads | Transactions | Successful | Failed | Execution Time | TPS |
|---:|---:|---:|---:|---:|---:|
| 1 | 50,000 | 50,000 | 0 | 48.56 sec | 1,029.70 |
| 5 | 50,000 | 50,000 | 0 | 22.29 sec | 2,242.77 |
| 10 | 50,000 | 50,000 | 0 | 73.53 sec | 680.00 |
| 20 | 50,000 | 50,000 | 0 | 281.46 sec | 177.64 |

### Performance Analysis

- A total of **200,000 transactions** were processed across all four configurations.
- All 200,000 transactions completed successfully, with zero failed transactions.
- The highest throughput was **2,242.77 transactions per second with 5 worker threads**.
- Increasing the worker-thread count beyond 5 resulted in reduced throughput.
- The performance drop at 10 and 20 threads suggests possible database contention, connection-pool pressure, or resource saturation.

### Database Verification

The latest benchmark results were verified directly in PostgreSQL.

- Total benchmark records: 200,000
- Successful records: 200,000
- Unique transaction IDs: 200,000
- Duplicate transaction IDs: 0

The benchmark demonstrates successful transaction processing and provides a basis for analyzing the impact of concurrency on database performance.

## Author

**Tanya Yadav**

GitHub: https://github.com/tanyayadav235