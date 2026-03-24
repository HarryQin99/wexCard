# Wex Card API Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a REST API for managing credit cards and purchase transactions with currency conversion via the Treasury Reporting Rates of Exchange API.

**Architecture:** Spring Boot REST API with JPA/PostgreSQL. Layered architecture: Controller → Service → Repository. Currency conversion is read-time only via external API calls. Amounts stored as `long` cents.

**Tech Stack:** Java 17, Spring Boot 3.4.x, Spring Data JPA, PostgreSQL (Docker Compose), Testcontainers + WireMock for testing, Gradle.

---

## File Structure

```
wex/
├── docker-compose.yml
├── build.gradle
├── src/
│   ├── main/
│   │   ├── java/org/wex/
│   │   │   ├── WexApplication.java
│   │   │   ├── model/
│   │   │   │   ├── Card.java
│   │   │   │   └── Transaction.java
│   │   │   ├── repository/
│   │   │   │   ├── CardRepository.java
│   │   │   │   └── TransactionRepository.java
│   │   │   ├── dto/
│   │   │   │   ├── CreateCardRequest.java
│   │   │   │   ├── CardResponse.java
│   │   │   │   ├── CreateTransactionRequest.java
│   │   │   │   ├── TransactionResponse.java
│   │   │   │   └── BalanceResponse.java
│   │   │   ├── service/
│   │   │   │   ├── CardService.java
│   │   │   │   ├── TransactionService.java
│   │   │   │   └── ExchangeRateService.java
│   │   │   ├── controller/
│   │   │   │   ├── CardController.java
│   │   │   │   └── TransactionController.java
│   │   │   └── exception/
│   │   │       ├── GlobalExceptionHandler.java
│   │   │       ├── CardNotFoundException.java
│   │   │       ├── TransactionNotFoundException.java
│   │   │       └── ExchangeRateNotFoundException.java
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/
│   │           ├── V1__create_cards_table.sql
│   │           └── V2__create_transactions_table.sql
│   └── test/
│       ├── java/org/wex/
│       │   ├── IntegrationTestBase.java
│       │   ├── controller/
│       │   │   ├── CardControllerIntegrationTest.java
│       │   │   └── TransactionControllerIntegrationTest.java
│       │   └── service/
│       │       └── ExchangeRateServiceTest.java
│       └── resources/
│           └── application-test.yml
```

---

## Schema Management — Flyway Migrations

This project uses **Flyway** for database schema management instead of JPA's `ddl-auto`. Versioned SQL migration files live in `src/main/resources/db/migration/` and run automatically on startup. Flyway tracks which migrations have been applied in a `flyway_schema_history` table, ensuring each migration runs exactly once.

- `V1__create_cards_table.sql` — creates `cards` table
- `V2__create_transactions_table.sql` — creates `transactions` table with FK to cards + index
- JPA is set to `ddl-auto: validate` — Hibernate verifies the schema matches the entities but never modifies it
- Future schema changes get new files (e.g., `V2__add_column.sql`) for a full audit trail

---

## Key Design Decisions

- **DTOs use boxed `Long`** (not primitive `long`) with `@NotNull` + `@Positive` to catch missing fields
- **Services use `@Transactional`** — `readOnly = true` on reads, writable on writes
- **`ExchangeRateService`** uses Spring's `RestClient` to call the Treasury API; null-safe handling on response body
- **`GlobalExceptionHandler`** handles `RestClientException` (Treasury API failures → 502) in addition to app exceptions
- **`IntegrationTestBase`** resets WireMock in `@BeforeEach` for test isolation across all test classes
- **Hibernate dialect** is auto-detected (not explicitly set)

---

### Task 1: Project Setup

**Files:** `docker-compose.yml`, `build.gradle`, `src/main/resources/application.yml`, `V1__create_cards_table.sql`, `V2__create_transactions_table.sql`

- [x] Create `docker-compose.yml` with PostgreSQL 16 Alpine
- [x] Update `build.gradle`: change Spring Boot to `3.4.1`, add `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `flyway-core`, `flyway-database-postgresql`, `postgresql`, Testcontainers, WireMock dependencies
- [x] Create `application.yml` with datasource config, `ddl-auto: validate`, and `treasury.api.base-url` property
- [x] Create `V1__create_cards_table.sql`: `id` UUID PK, `credit_limit_in_cents` BIGINT NOT NULL, `created_at` TIMESTAMPTZ NOT NULL
- [x] Create `V2__create_transactions_table.sql`: `id` UUID PK, `card_id` UUID NOT NULL FK → cards, `description` VARCHAR(50) NOT NULL, `transaction_date` DATE NOT NULL, `amount_in_cents` BIGINT NOT NULL, `created_at` TIMESTAMPTZ NOT NULL, index on `card_id`
- [ ] Verify app boots with `docker compose up -d && ./gradlew bootRun`
- [ ] Commit

---

### Task 2: Card Entity, Repository, DTOs

**Files:** `Card.java`, `CardRepository.java`, `CreateCardRequest.java`, `CardResponse.java`

- [ ] Create `Card` entity with UUID id, `creditLimitInCents` (long), `createdAt` (Instant via `@PrePersist`)
- [ ] Create `CardRepository` extending `JpaRepository<Card, UUID>`
- [ ] Create `CreateCardRequest` record with `@NotNull @Positive Long creditLimitInCents`
- [ ] Create `CardResponse` record with `id` and `creditLimitInCents`
- [ ] Commit

---

### Task 3: Transaction Entity, Repository, DTOs

**Files:** `Transaction.java`, `TransactionRepository.java`, `CreateTransactionRequest.java`, `TransactionResponse.java`, `BalanceResponse.java`

- [ ] Create `Transaction` entity with UUID id, `@ManyToOne Card`, `description` (max 50), `transactionDate` (LocalDate), `amountInCents` (long), `createdAt`. Add `@Index` on `card_id`
- [ ] Create `TransactionRepository` with `sumAmountByCardId(UUID)` using `@Query` with `COALESCE(SUM(...), 0)`
- [ ] Create `CreateTransactionRequest` record with validation (`@NotBlank`, `@Size(max=50)`, `@NotNull`, `@NotNull @Positive`)
- [ ] Create `TransactionResponse` record: `id`, `description`, `transactionDate`, `originalAmountInCents`, `exchangeRate` (BigDecimal, nullable), `convertedAmount` (BigDecimal, nullable)
- [ ] Create `BalanceResponse` record: `cardId`, `creditLimitInCents`, `totalSpentInCents`, `availableBalanceInCents`, `exchangeRate` (nullable), `convertedAvailableBalance` (nullable)
- [ ] Commit

---

### Task 4: Exception Classes and Global Error Handler

**Files:** `CardNotFoundException.java`, `TransactionNotFoundException.java`, `ExchangeRateNotFoundException.java`, `GlobalExceptionHandler.java`

- [ ] Create three `RuntimeException` subclasses
- [ ] Create `GlobalExceptionHandler` with `@RestControllerAdvice` using `ProblemDetail` responses:
  - `CardNotFoundException` → 404
  - `TransactionNotFoundException` → 404
  - `ExchangeRateNotFoundException` → 400
  - `MethodArgumentNotValidException` → 400
  - `RestClientException` → 502 (Treasury API errors)
- [ ] Commit

---

### Task 5: ExchangeRateService

**Files:** `ExchangeRateService.java`

- [ ] Create service that uses `RestClient` with configurable base URL (`${treasury.api.base-url}`)
- [ ] `getExchangeRate(currency, transactionDate)` — queries Treasury API with filter: `country_currency_desc:eq:{currency},record_date:lte:{txnDate},record_date:gte:{txnDate - 6 months}`, sorted by `-record_date`, page size 1. Throws `ExchangeRateNotFoundException` if no data
- [ ] `getLatestExchangeRate(currency)` — queries with just currency filter, sorted `-record_date`, page size 1
- [ ] Private `fetchRates` helper with null-safe body handling (check body != null before `.get("data")`)
- [ ] Commit

---

### Task 6: CardService and CardController

**Files:** `CardService.java`, `CardController.java`

- [ ] `CardService`:
  - `createCard(creditLimitInCents)` — saves and returns Card
  - `getCard(id)` — finds or throws `CardNotFoundException`
  - `getBalance(cardId, currency)` — calculates `creditLimit - sumTransactions`, optionally converts using `getLatestExchangeRate`. Use `@Transactional(readOnly = true)` on `getBalance`
  - Conversion math: `BigDecimal.valueOf(cents).multiply(rate).divide(100, 2, HALF_UP)`
- [ ] `CardController`:
  - `POST /api/cards` → 201
  - `GET /api/cards/{cardId}/balance?currency=` → 200
- [ ] Commit

---

### Task 7: TransactionService and TransactionController

**Files:** `TransactionService.java`, `TransactionController.java`

- [ ] `TransactionService`:
  - `createTransaction(cardId, description, date, amount)` — validates card exists, saves transaction
  - `getTransaction(id, currency)` — retrieves transaction, optionally converts using `getExchangeRate`. Use `@Transactional(readOnly = true)` on `getTransaction`
- [ ] `TransactionController`:
  - `POST /api/cards/{cardId}/transactions` → 201
  - `GET /api/transactions/{id}?currency=` → 200
- [ ] Commit

---

### Task 8: Integration Test Base

**Files:** `IntegrationTestBase.java`, `application-test.yml`

- [ ] Create `application-test.yml` with `spring.flyway.clean-disabled: false` and `spring.jpa.hibernate.ddl-auto: validate` (Flyway handles schema; clean + migrate runs before each test context)
- [ ] Create abstract `IntegrationTestBase`:
  - `@SpringBootTest`, `@AutoConfigureMockMvc`, `@Testcontainers`, `@ActiveProfiles("test")`
  - PostgreSQL Testcontainer
  - WireMock server (dynamic port) with `@BeforeAll`/`@AfterAll` lifecycle
  - `@BeforeEach` that calls `wireMock.resetAll()` for test isolation
  - `@DynamicPropertySource` for datasource URL and `treasury.api.base-url`
- [ ] Commit

---

### Task 9: Card Integration Tests

**Files:** `CardControllerIntegrationTest.java`

- [ ] `createCard_returnsCreatedWithId` — POST, assert 201 + UUID + credit limit
- [ ] `createCard_invalidLimit_returnsBadRequest` — negative limit, assert 400
- [ ] `getBalance_noTransactions_returnsFullLimit` — create card, get balance, assert full credit limit
- [ ] `getBalance_withCurrencyConversion` — stub WireMock with rate 1.35, assert converted amount
- [ ] `getBalance_cardNotFound_returns404`
- [ ] Run tests, commit

---

### Task 10: Transaction Integration Tests

**Files:** `TransactionControllerIntegrationTest.java`

- [ ] Create a card in `@BeforeEach`
- [ ] `createTransaction_returnsCreated` — POST transaction, assert 201 + fields
- [ ] `createTransaction_cardNotFound_returns404`
- [ ] `getTransaction_withCurrencyConversion` — stub WireMock, assert exchange rate + converted amount
- [ ] `getTransaction_noExchangeRate_returnsBadRequest` — stub empty data, assert 400
- [ ] `getTransaction_notFound_returns404`
- [ ] `getBalance_afterTransactions_reflectsSpending` — create transaction, check balance reflects spending
- [ ] Run all tests, commit

---

### Task 11: ExchangeRateService Unit Tests

**Files:** `ExchangeRateServiceTest.java`

- [ ] Standalone WireMock (no Spring context needed)
- [ ] `getExchangeRate_returnsRate` — stub response, verify correct BigDecimal returned
- [ ] `getExchangeRate_noData_throwsException` — stub empty data, assert exception
- [ ] `getLatestExchangeRate_returnsRate`
- [ ] Run tests, commit

---

### Task 12: Final Cleanup and Verify

- [ ] Remove default `WexApplicationTests.java`
- [ ] Run full test suite: `./gradlew clean test`
- [ ] Smoke test with Docker Compose: `docker compose up -d && ./gradlew bootRun`, curl POST a card
- [ ] Final commit
