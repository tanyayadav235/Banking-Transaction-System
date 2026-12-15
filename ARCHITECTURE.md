
# System Architecture

```mermaid
flowchart TD
    A[Client / Transaction Request] --> B[TransactionService]

    B --> C[Validation and Business Logic]
    C --> D[Transaction Processing]

    D --> E[DAO Layer]
    E --> F[(PostgreSQL Database)]

    D --> G[ThreadPoolManager]
    G --> H[ConcurrentTransactionExecutor]
    H --> B

    B --> I[Transaction Audit]
    B --> J[Failed Transaction Tracking]

    K[JUnit Tests] --> B
    L[Performance Benchmark] --> G
```
