
# Entity Relationship Diagram

```mermaid
erDiagram
    CUSTOMER ||--o{ ACCOUNT : owns
    ACCOUNT ||--o{ TRANSACTIONS : source_account
    ACCOUNT ||--o{ TRANSACTIONS : destination_account
    TRANSACTIONS ||--o{ TRANSACTION_AUDIT : generates
    TRANSACTIONS ||--o{ FAILED_TRANSACTION : records

    CUSTOMER {
        bigint customer_id PK
        varchar name
        varchar email
        varchar phone
    }

    ACCOUNT {
        bigint account_id PK
        bigint customer_id FK
        varchar account_number
        numeric balance
        varchar status
    }

    TRANSACTIONS {
        varchar transaction_id PK
        bigint source_account_id FK
        bigint destination_account_id FK
        numeric amount
        varchar type
        varchar status
        timestamp created_at
    }

    TRANSACTION_AUDIT {
        bigint audit_id PK
        varchar transaction_id FK
        varchar thread_name
        varchar operation
        varchar execution_status
        numeric processing_time_ms
    }

    FAILED_TRANSACTION {
        bigint failure_id PK
        varchar transaction_id FK
        bigint account_id FK
        varchar failure_reason
        varchar error_category
    }
```
