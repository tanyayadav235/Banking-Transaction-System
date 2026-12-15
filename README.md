# Banking Transaction Processing System

A Java-based banking transaction processing system built with PostgreSQL and JDBC. The project focuses on secure transaction handling, database consistency, idempotency, and concurrent transaction processing.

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

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend development |
| PostgreSQL | Relational database |
| JDBC | Database connectivity |
| Maven | Dependency management |
| JUnit 5 | Unit and integration testing |
| SLF4J / Logback | Logging |
| IntelliJ IDEA | Development environment |

## Project Structure

```text
BankingTransactionSystem/
│
├── src/
│   ├── main/
│   │   └── java/com/banking/
│   │       ├── model/
│   │       ├── dao/
│   │       ├── service/
│   │       └── simulator/
│   │
│   └── test/
│       └── java/com/banking/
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
5. Configure your database connection in the project.

Update the database connection settings with your local PostgreSQL username and password. Do not commit database credentials to GitHub.

## Running the Project

1. Clone the repository:

```bash
git clone https://github.com/heyimtanya/Banking-Transaction-System.git
```

2. Open the project in IntelliJ IDEA.
3. Configure PostgreSQL credentials.
4. Load Maven dependencies.
5. Run the required Java classes from IntelliJ.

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

All 8 implemented JUnit tests passed during testing.

## Performance Benchmark

A benchmark was conducted using 500 transactions for each worker-thread configuration.

| Worker Threads | Transactions | Successful | Failed | Execution Time | TPS |
|---:|---:|---:|---:|---:|---:|
| 1 | 500 | 500 | 0 | 33.89 sec | 14.75 |
| 5 | 500 | 500 | 0 | 9.93 sec | 50.35 |
| 10 | 500 | 500 | 0 | 7.95 sec | 62.90 |
| 20 | 500 | 500 | 0 | 7.29 sec | 68.60 |

**Observation:** Throughput increased with the number of worker threads. The highest measured throughput was 68.60 transactions per second with 20 threads.

Note: The benchmark used a single account for deposits, so database row contention may influence the results. This was a 500-transaction test per configuration, not a 50,000-transaction test.

## Author

**Tanya Yadav**

GitHub: https://github.com/heyimtanya
