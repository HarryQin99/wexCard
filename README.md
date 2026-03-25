# WexCard API

A REST API for managing credit cards and purchase transactions with currency conversion via the [Treasury Reporting Rates of Exchange API](https://fiscaldata.treasury.gov/datasets/treasury-reporting-rates-exchange/treasury-reporting-rates-of-exchange).

## Tech Stack

- Java 17, Spring Boot 3.4.1
- PostgreSQL 16 (via Docker Compose)
- Flyway for database migrations
- Gradle

## Running the Service

### Option 1: Docker Compose (recommended)

Starts both PostgreSQL and the app:

```bash
docker compose up --build
```

The API will be available at `http://localhost:8080`.

### Option 2: Local development

Start PostgreSQL:

```bash
docker compose up -d db
```

Run the app:

```bash
./gradlew bootRun
```

## Running Tests

```bash
./gradlew test
```

## API Endpoints

### 1. Create a Card

```bash
curl -X POST http://localhost:8080/api/cards \
  -H "Content-Type: application/json" \
  -d '{"creditLimitInCents": 100000}'
```

Response (201):
```json
{
  "id": "787c2eb2-90dc-4cc9-ac4c-77913e9ec4fe",
  "creditLimitInCents": 100000
}
```

### 2. Make a Purchase

```bash
curl -X POST http://localhost:8080/api/cards/{cardId}/transactions \
  -H "Content-Type: application/json" \
  -d '{"description": "Groceries", "transactionDate": "2025-03-15", "amountInCents": 5000}'
```

Response (201):
```json
{
  "id": "e0c329fc-a9c1-4741-9e34-65ea12d376f2",
  "description": "Groceries",
  "transactionDate": "2025-03-15",
  "originalAmountInCents": 5000,
  "currency": null,
  "exchangeRate": null,
  "convertedAmountInCents": null
}
```

### 3. Get Available Currency Codes

```bash
curl http://localhost:8080/api/currencies
```

Response (200):
```json
["Canada-Dollar", "Euro Zone-Euro", "Japan-Yen", "United Kingdom-Pound", "..."]
```

> **Note:** Currency names with spaces (e.g., `Burkina Faso-Cfa Franc`) must be URL-encoded when used as query parameters. Replace spaces with `%20` (e.g., `?currency=Burkina%20Faso-Cfa%20Franc`).

### 4. Retrieve a Transaction

Without currency conversion:
```bash
curl "http://localhost:8080/api/transactions/{transactionId}"
```

With currency conversion:
```bash
curl "http://localhost:8080/api/transactions/{transactionId}?currency=Canada-Dollar"
```

Response (200):
```json
{
  "id": "e0c329fc-a9c1-4741-9e34-65ea12d376f2",
  "description": "Groceries",
  "transactionDate": "2025-03-15",
  "originalAmountInCents": 5000,
  "currency": "Canada-Dollar",
  "exchangeRate": 1.438,
  "convertedAmountInCents": 7190
}
```

If no exchange rate is available within 6 months of the transaction date, returns 400.

### 5. Retrieve Available Balance

Without currency conversion:
```bash
curl "http://localhost:8080/api/cards/{cardId}/balance"
```

With currency conversion:
```bash
curl "http://localhost:8080/api/cards/{cardId}/balance?currency=Canada-Dollar"
```

Response (200):
```json
{
  "cardId": "787c2eb2-90dc-4cc9-ac4c-77913e9ec4fe",
  "creditLimitInCents": 100000,
  "totalSpentInCents": 5000,
  "availableBalanceInCents": 95000,
  "currency": "Canada-Dollar",
  "exchangeRate": 1.369,
  "convertedAvailableBalanceInCents": 130055
}
```

When the `currency` parameter is omitted, `currency`, `exchangeRate`, and converted fields return `null` and amounts remain in USD cents.

## Notes for Reviewer

This assessment was built with the assistance of [Claude Code](https://claude.ai/claude-code), Anthropic's AI coding agent. All design decisions, architecture choices, and code review were driven by Harry Qin.

Design decisions and details beyond the base requirements:

- **Flyway migrations over JPA ddl-auto** — Schema is managed through versioned SQL files (`V1__`, `V2__`), giving a full audit trail of database changes. Hibernate is set to `validate` only, so the app fails fast if schema and entities drift apart.

- **All amounts consistently in cents** — Both stored and converted amounts use `long` cents throughout the API, avoiding floating-point rounding issues. Conversion to a target currency happens at read-time only, using `BigDecimal` with `HALF_UP` rounding.

- **Currency validation at the controller layer** — Invalid currency names are rejected with a 400 before reaching the service layer. The `/api/currencies` endpoint was added so consumers can discover valid currency names without consulting external documentation.

- **Amount guardrails** — Both card credit limits and transaction amounts are capped at $1,000,000 (100,000,000 cents) and must be positive. Validation happens at the request boundary via Bean Validation annotations, preventing unreasonable values from entering the system.

- **Read-only transactions** — `@Transactional(readOnly = true)` on read paths allows the JPA provider to skip dirty-checking and potentially route to read replicas.

- **Multi-stage Docker build** — The Dockerfile separates the Gradle build stage from the runtime image, keeping the final image small (JRE only, no build tools or source code).

- **Unit tests with WireMock** — `ExchangeRateService` is tested against a standalone WireMock server, verifying actual HTTP request/response behavior without hitting the real Treasury API. Controller and service layers are tested independently with `@WebMvcTest` and Mockito.
