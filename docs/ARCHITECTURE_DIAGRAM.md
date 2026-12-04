# Architecture Diagram

Layered modular monolith (ADR-002). The ER diagram is in ER_DIAGRAM.png.

Each diagram is shown as a PNG, so it displays in any browser. The
Mermaid source is kept below each image. To regenerate an image after
editing its source (Kroki renders Mermaid server-side):

    curl -X POST -H "Content-Type: text/plain" --data-binary @diagram.mmd https://kroki.io/mermaid/png -o docs/diagrams/<name>.png

## 1. Components

![Component diagram](diagrams/components.png)

<details>
<summary>Mermaid source</summary>

```mermaid
flowchart TB
    subgraph Input["Request sources"]
        SIM["TransactionSimulator<br/>seeded workload<br/>(simulator)"]
        BMK["BenchmarkRunner / BenchmarkCommand<br/>benchmark profile only<br/>(benchmark)"]
    end

    subgraph Concurrency["Concurrency (concurrency)"]
        EXE["TransactionExecutor<br/>bounded ThreadPoolExecutor<br/>blocking submit (backpressure)<br/>workers: txn-worker-N"]
    end

    subgraph Service["Service layer (service)"]
        VAL["TransactionRequestValidator<br/>REJECTED on invalid input"]
        PRC["TransactionProcessingService<br/>T2 financial transaction<br/>T3 failure recording"]
        CLM["TransactionClaimService<br/>T1 ID claim<br/>ON CONFLICT DO NOTHING"]
    end

    subgraph Repo["Repository layer (repository, Spring JDBC)"]
        AR["AccountRepository<br/>SELECT ... FOR UPDATE"]
        TR["TransactionRepository"]
        AUD["TransactionAuditRepository"]
        FR["FailedTransactionRepository"]
    end

    subgraph DB["PostgreSQL 17"]
        POOL["HikariCP pool<br/>max 20 connections"]
        TBL[("customers<br/>accounts<br/>transactions<br/>transaction_audit<br/>failed_transactions")]
    end

    LOG["SLF4J + Logback<br/>structured key=value logs<br/>masked accounts"]

    SIM --> BMK
    BMK -->|submit| EXE
    EXE -->|processRequest| VAL
    VAL --> PRC
    PRC --> CLM
    CLM --> TR
    PRC --> AR
    PRC --> TR
    PRC --> AUD
    PRC --> FR
    AR & TR & AUD & FR --> POOL --> TBL
    PRC -.-> LOG
    EXE -.-> LOG
```

</details>

## 2. Processing of One Request

![Request sequence diagram](diagrams/request-sequence.png)

<details>
<summary>Mermaid source</summary>

```mermaid
sequenceDiagram
    autonumber
    participant W as Worker thread
    participant V as Validator
    participant S as ProcessingService
    participant C as ClaimService
    participant DB as PostgreSQL

    W->>V: validate(request)
    alt invalid input
        V-->>S: InvalidTransactionException
        S->>DB: TR: insert REJECTED row + failure + audit, commit
        S-->>W: REJECTED
    else valid
        S->>C: claim(transactionId)
        C->>DB: T1: INSERT ... ON CONFLICT DO NOTHING, commit
        alt ID already exists
            C-->>S: duplicate (completed / in progress / conflict)
            S-->>W: replayed status or REJECTED DUPLICATE_TRANSACTION
        else claimed (row is PROCESSING)
            S->>DB: T2 begin
            S->>DB: SELECT ... FOR UPDATE (transfers: lower account_id first)
            S->>DB: check status and balance on locked rows
            S->>DB: update balances, details, status SUCCESS, audit
            alt business rule or database error
                DB-->>S: exception, T2 rolled back (no balance change)
                S->>DB: T3: status FAILED + failure + audit, commit
                S-->>W: FAILED
            else
                S->>DB: T2 commit
                S-->>W: SUCCESS
            end
        end
    end
```

</details>

## 3. Database Environments (ADR-017, ADR-022)

![Database environments diagram](diagrams/database-environments.png)

<details>
<summary>Mermaid source</summary>

```mermaid
flowchart LR
    DEV["dev profile"] --> D1[("banking_db<br/>banking_user<br/>no DELETE")]
    TEST["test profile<br/>mvn test"] --> D2[("banking_test_db<br/>banking_test_user<br/>no TRUNCATE")]
    BEN["benchmark profile"] --> D3[("banking_benchmark_db<br/>banking_benchmark_user<br/>TRUNCATE allowed, reset per run")]
```

</details>

Each user can connect only to its own database. The benchmark reset
also refuses to run unless current_database() is
banking_benchmark_db.
