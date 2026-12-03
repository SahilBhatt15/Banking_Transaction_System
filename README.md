
# Multi-Threaded Banking Transaction Processing System

## Project Overview

A Java-based banking transaction processing system developed as part of the Newgen Software technical assignment.

The project aims to process banking transactions efficiently while ensuring financial accuracy, thread safety, database consistency, idempotency, and auditability.

## Project Objectives

- Implement deposit, withdrawal, and account-to-account transfer operations.
- Ensure safe concurrent transaction processing.
- Prevent duplicate financial transactions.
- Maintain transaction history, audit records, and failure details.
- Implement automated unit and integration tests.
- Process at least 50,000 simulated transactions.
- Compare performance using 1, 5, 10, and 20 worker threads.
- Implement mandatory SQL reports and query optimization.

## Selected Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 LTS | Core application development |
| Spring Boot | Application framework |
| Apache Maven | Dependency and build management |
| PostgreSQL 17.12 | Relational database |
| Spring JDBC | Database connectivity |
| HikariCP | Database connection pooling |
| ThreadPoolExecutor | Concurrent transaction processing |
| SLF4J and Logback | Structured logging |
| JUnit 5 | Automated testing |
| Git | Version control |
| VS Code | Development environment |

## Architecture

Layered Modular Monolith Architecture.

## Development Environment

- Operating System: Windows 11
- Java: Eclipse Temurin 21.0.13.1 LTS
- Maven: 3.10.2
- PostgreSQL: 17.12
- Git: 2.54.0.windows.1
- Database Management Tool: pgAdmin 4

## Development Status

Project initialization is currently in progress.

Banking operations, database schema, concurrency mechanisms, automated tests, and performance benchmarks are pending implementation and verification.

## Developer

Sahil Bhatt

## Disclaimer

This application is an educational technical assignment.
It uses synthetic customer data and simulated financial
transactions and is not intended for real-world banking use.
