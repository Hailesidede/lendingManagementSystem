# Enterprise Lending & Origination Engine 🚀

![Java](https://img.shields.io/badge/Java-17-orange.svg)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.0-brightgreen.svg)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-14%2B-blue.svg)
![Kafka](https://img.shields.io/badge/Kafka-Event--Driven-black.svg)
![License](https://img.shields.io/badge/License-MIT-green.svg)

An **enterprise-grade, event-driven Spring Boot application** designed to automate the complete lending lifecycle. Built strictly on **Domain-Driven Design (DDD)** principles and a robust **Event-Driven Architecture (EDA)**, this system handles dynamic product configuration, loan origination, complex installment scheduling, deterministic repayment ingestion, and asynchronous multi-channel notifications.

---

## 🏗 Architecture Overview

The application adopts a modular monolith approach, logically segregating bounded contexts while utilizing Apache Kafka for decoupled, asynchronous inter-domain communication. 

### High-Level System Architecture

```mermaid
graph TD
    Client[Web/Mobile Client] -->|REST API| Gateway[API Controllers]
    Gateway --> CustomerCtx[Customer Module]
    Gateway --> ProductCtx[Product Module]
    Gateway --> LoanCtx[Loan Origination & Management]
    Gateway --> RepaymentCtx[Repayment Ingestion]
    
    LoanCtx -.->|Publish Events| Kafka[(Apache Kafka Event Bus)]
    RepaymentCtx -.->|Publish Events| Kafka
    
    Kafka -.->|Consume Events| NotificationCtx[Notification Module]
    
    CustomerCtx --> DB[(PostgreSQL)]
    ProductCtx --> DB
    LoanCtx --> DB
    NotificationCtx --> DB
    
    subgraph Background Processing
    SweepJob[Sweep Job Orchestrator] -->|Paginated Processing| LoanCtx
    end
```

### Core Architectural Highlights
- **Domain Segregation**: Strict feature-by-package domains (`Customer`, `Product`, `Loan`, `Notification`). 
- **Event-Driven Notifications**: Core ledger is fully decoupled from the notification engine. Financial events (`OverdueEvent`, `PaymentReceivedEvent`) are dispatched to Kafka topics.
- **Enterprise Batch Processing**: Automated sweep jobs evaluate overdue loans. Processing is paginated and utilizes `Propagation.REQUIRES_NEW` to isolate financial state transitions, preventing single-row lock poisoning and OOM errors.
- **Idempotency & Concurrency**: Repayment ingestion relies on strict idempotency keys (`gatewayReceiptNumber`) and optimistic locking (`@Version`) to prevent double-charging in high-concurrency scenarios.
- **Dynamic Rule Engine**: Notification routing dynamically evaluates customer segment, product type, and opt-in preferences to select the appropriate channel (Email/SMS).

---

## 🧠 Core Domain Modules

### 1. Product Module
Responsible for the creation and dynamic configuration of loan products.
* **Flexible Tenure**: Supports fixed terms (e.g., 30 days) and configurable periodic intervals (DAYS, MONTHS).
* **Advanced Fee Engine**: 
  * *Service Fee*: Fixed or percentage-based (applied at origination/disbursement).
  * *Daily Accrual*: Daily interest fees on outstanding balances.
  * *Late Fees*: Configurable grace periods ("Days After Due") and triggers for overdue penalties.

### 2. Loan Management
Emphasizes granular control over structural loan states and billing cycles.
* **Structure Options**: Supports both single lump-sum and structured installment models.
* **Billing Cycles**: 
  * *Individual Due Dates*: Derived naturally from origination and tenure.
  * *Consolidated Billing*: Dynamically shifts installment due dates mathematically to align with a customer's preferred day, auto-applying daily interest proration for the shift gap.
* **Sweep Job Orchestration**: Asynchronous CRON-triggered batches to sweep and penalize overdue loans efficiently.
* **State Machine Guardrails**: Entities strictly transition (`OPEN` ➔ `OVERDUE` ➔ `CLOSED` ➔ `WRITTEN_OFF`).

### 3. Customer Profile Module
Maintains KYC details, preferences, and dynamic credit limit evaluations based on internal scoring and historical repayment velocity.

### 4. Notification Module
A decoupled event listener that acts on the system's financial pulse.
* **Strategy Pattern**: Extensible `EmailSenderStrategy` and `SmsSenderStrategy` channels.
* **Template Management**: Admin configuration of text templates with `{variable}` substitution (e.g., "Hello {name}, your payment of {amount} is due").

---

## 🛠 Technology Stack

* **Language**: Java 17 (Records, Sealed Classes, Pattern Matching)
* **Framework**: Spring Boot 3.3.0
* **Database**: PostgreSQL with Hibernate / Spring Data JPA
* **Message Broker**: Apache Kafka (Spring Kafka, Spring Retry)
* **API / Web**: Spring Web, RestClient, Validation
* **Tooling**: Lombok, Maven, Docker Compose, Liquibase (Migrations)

---

## 🚀 Setup & Installation

### 1. Prerequisites
* **Java 17 JDK**
* **Maven 3.8+**
* **Docker & Docker Compose** (for Kafka & DB infrastructure)

### 2. Infrastructure Spin-up
Instead of installing PostgreSQL and Kafka manually, use the provided `docker-compose.yml` to launch the infrastructure instantly:

```bash
# Launch PostgreSQL and Apache Kafka (Zookeeper/Broker)
docker-compose up -d
```

### 3. Application Configuration
Ensure your `src/main/resources/application.properties` connects to the Dockerized instances:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/lending_db
spring.datasource.username=postgres
spring.datasource.password=postgres

# Auto-provision DB Schema and load Seed Data
spring.jpa.hibernate.ddl-auto=create-drop
spring.sql.init.mode=always
spring.jpa.defer-datasource-initialization=true

# Kafka Broker
spring.kafka.bootstrap-servers=localhost:9092
```

### 4. Build & Run
The application ships with a `data.sql` script that auto-injects robust seed data (Mock Customers, "Payday Express" Product, Templates, and Active/Overdue Loans).

```bash
# Clean, compile, and run tests
mvn clean install -U

# Run the Spring Boot application
mvn spring-boot:run
```

Watch the startup logs: You will see Kafka topics provisioned, the database seeded, and the `LoanSweepOrchestrator` initializing its first batch processing cycle.

---

## 📖 API Reference & Usage Guide

*All endpoints consume/produce `application/json` and utilize UUIDs to prevent IDOR.*

### 👤 Customer Module
**Register a Customer**
```http
POST /api/v1/customers
{
  "firstName": "Jane",
  "lastName": "Doe",
  "email": "jane.doe@example.com",
  "preferredBillingDay": 15
}
```

**Retrieve Customer limits and profile**
```http
GET /api/v1/customers/{customerId}
```

### 📦 Product Module
**Create an advanced Loan Product**
```http
POST /api/v1/products
{
  "name": "Micro-Business Advance",
  "tenureType": "MONTHS",
  "tenureValue": 12,
  "serviceFeePercentage": 2.5,
  "dailyInterestRate": 0.05,
  "lateFeeAmount": 50.00,
  "daysAfterDueForLateFee": 3
}
```

### 💸 Loan Origination
**Originate a Loan with Consolidated Billing**
```http
POST /api/v1/origination/apply
{
  "customerId": "uuid-here",
  "productId": "uuid-here",
  "principalAmount": 5000.00,
  "isConsolidatedBilling": true
}
```
*Note: If `isConsolidatedBilling` is true, the engine recalculates the exact prorated gap days to align with the customer's `preferredBillingDay`.*

### 🏦 Repayment Ingestion
**Webhook for Gateway Payments**
```http
POST /api/v1/repayments
{
  "loanId": "uuid-here",
  "amount": 1050.00,
  "gatewayReceiptNumber": "TXN_STRIPE_998822"
}
```
*Behavior: Engine validates idempotency against `TXN_STRIPE_998822`, locks the row optimistically, pays off fees first, then principal, and fires a `PaymentReceivedEvent` to Kafka.*

---

## 🎨 Design Patterns Implemented

1. **Domain-Driven Design (DDD)**: High cohesion within bounded contexts, preventing "God classes".
2. **Event-Driven / Pub-Sub**: Kafka decouples high-throughput financial transactions from latency-prone network calls (email/SMS).
3. **Strategy Pattern**: `NotificationSender` dynamically switches behaviors (`EmailStrategy` vs `SmsStrategy`) without touching core logic.
4. **State Machine**: Loan statuses are encapsulated via strict enum transitions, rejecting illegal state changes (e.g., `CLOSED` to `OPEN`).
5. **Orchestrator Pattern**: Batch processing is split into an *Orchestrator* (handles pagination/retries) and a *Processor* (handles deterministic math and DB transactions per chunk).

---

## 🧪 Testing Strategy
- **Unit Tests**: Using JUnit 5 and Mockito to heavily test the financial mathematics (proration, fee application) in isolation.
- **Integration Tests**: `@SpringBootTest` utilizing **Testcontainers** to spin up ephemeral PostgreSQL and Kafka instances to ensure end-to-end repository and broker stability.

---

> **Built for scale, precision, and extensibility.**  
> *Developed as a technical showcase for Enterprise Java Architecture.*