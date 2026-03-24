# Wex Card API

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

### Requirement 1: Create a Card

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

### Requirement 2: Store a Purchase Transaction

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
  "exchangeRate": null,
  "convertedAmount": null
}
```

### Requirement 3: Retrieve a Transaction in a Specified Currency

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
  "exchangeRate": 1.438,
  "convertedAmount": 71.90
}
```

If no exchange rate is available within 6 months of the transaction date, returns 400.

### Requirement 4: Retrieve the Available Balance in a Specified Currency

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
  "exchangeRate": 1.369,
  "convertedAvailableBalance": 1300.55
}
```

The `currency` parameter is optional on both GET endpoints. Without it, amounts are returned in USD cents without conversion.

### List Available Currencies

```bash
curl http://localhost:8080/api/currencies
```

Response (200):
```json
["Canada-Dollar", "Euro Zone-Euro", "Japan-Yen", "United Kingdom-Pound", "..."]
```

## Currency Names

Currency names must match the Treasury API format. Use the `/api/currencies` endpoint above to get the full list of available currencies.
