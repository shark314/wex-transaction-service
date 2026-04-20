# WEX Purchase Transaction & Currency Conversion API

A production-ready RESTful service built with **Java 25** and **Spring Boot 4.0.5** that allows users to store purchase transactions and retrieve them converted into various global currencies using the official [Treasury Reporting Rates of Exchange API](https://fiscaldata.treasury.gov/datasets/treasury-reporting-rates-exchange/treasury-reporting-rates-of-exchange).

## Features & Requirements Met

- **Requirement 1:** Stores purchase transactions with an ID (UUID), Description (Max 50 chars), Date, and Amount (Positive, rounded to nearest cent).
- **Requirement 2:** Retrieves the transaction converted to a requested currency.
- **Modern Java Architecture:**
  - Utilizes **Java 25 Records** for immutable Data Transfer Objects (DTOs), entirely removing boilerplate code.
  - Uses a simple JPA entity model where mutability and a zero-argument constructor are required by Hibernate.
- **Conversion Logic:** Matches the exact purchase date or looks back up to 6 months for the closest exchange rate. Sorts by `-record_date` to ensure the most recent rate prior to the purchase date is used.
- **Production Readiness:** Centralized exception handling, RESTful status codes, mocked external API tests, declarative validation, and an in-memory database configuration for fast local setup.

## Edge Cases Handled Successfully

1. **Description Validation:** Rejects descriptions longer than 50 characters (HTTP 400).
2. **Amount Constraints:** Rejects negative and zero values. Automatically rounds trailing decimal inputs with `RoundingMode.HALF_UP` to ensure strict financial precision.
3. **No Target Currency Found:** If the Treasury API returns no data within 6 months of the `purchaseDate`, the app returns an HTTP 400 with a clear failure reason.
4. **Treasury API Latency/Failure:** External API failures are caught and translated into a safe error response without crashing the server.
5. **Exact Match Not Required:** Treasury API filtering (`record_date:lte` and `record_date:gte`) supports dates occurring between Treasury publishing cycles.

## Technology Stack

- Java 25
- Spring Boot 4.0.5
- Spring Web, Spring Data JPA, Spring Validation
- H2 In-Memory Database
- JUnit 5, Mockito, MockMvc, MockRestServiceServer
- JaCoCo for coverage reporting and threshold enforcement

## Getting Started

### Prerequisites

Make sure you have **Java 25** and **Maven** installed on your machine.

### Run the Application

Navigate to the root directory where `pom.xml` is located and run this in **PowerShell**:

```powershell
mvn spring-boot:run
```

The application will start on `http://localhost:8080`.

### Database Access

You can view the in-memory H2 database via a web browser:

- **URL:** `http://localhost:8080/h2-console`
- **JDBC URL:** `jdbc:h2:mem:wexdb`
- **User:** `sa`
- **Password:** *(leave empty)*

Your next step in this H2 console is to inspect the actual app table and see whether it already has any data.

In the big `SQL statement` box, run these one by one:

```sql
SHOW TABLES;
```

```sql
SELECT * FROM PURCHASE_TRANSACTIONS;
```

If that table is empty, that is expected for this project because it uses an in-memory DB (`jdbc:h2:mem:wexdb`), so data only exists while the app is running. The fastest flow is:

1. Keep the Spring Boot app running.
2. Create a transaction through the API:

```powershell
Invoke-RestMethod `
  -Method Post `
  -Uri "http://localhost:8080/api/transactions" `
  -ContentType "application/json" `
  -Body '{"description":"Office Supplies","transactionDate":"2023-11-05","amountUsd":150.46}'
```

3. Come back to H2 and run:

```sql
SELECT * FROM PURCHASE_TRANSACTIONS;
```

A few quick notes:

- `PURCHASE_TRANSACTIONS` is the main table you care about.
- `INFORMATION_SCHEMA` is just H2 system metadata, so you can ignore it for now.
- The `Users` item is DB users, not your application data.
- Because this is an in-memory database, restarting the app clears the data.

PowerShell is treating `curl` as `Invoke-WebRequest`, so the Unix-style flags `-X`, `-H`, and `-d` do not work there. Also, `^` is `cmd` continuation, not PowerShell.

If you want a `curl`-style alternative, use `curl.exe`:

```powershell
curl.exe -X POST "http://localhost:8080/api/transactions" `
  -H "Content-Type: application/json" `
  -d "{\"description\":\"Office Supplies\",\"transactionDate\":\"2023-11-05\",\"amountUsd\":150.46}"
```

After it returns JSON with an `id`, go back to H2 and run:

```sql
SELECT * FROM PURCHASE_TRANSACTIONS;
```

## API Endpoints

### 1. Store a Purchase Transaction

**POST** `/api/transactions`

**Request Body:**

```json
{
  "description": "Office Supplies",
  "transactionDate": "2023-11-05",
  "amountUsd": 150.457
}
```

*Note: `amountUsd` will be automatically rounded to `150.46` upon saving.*

**Response (HTTP 201 Created):**

```json
{
  "id": "c1f13b63-8f55-4a25-a1b8-7c3e2f5b4522",
  "description": "Office Supplies",
  "transactionDate": "2023-11-05",
  "amountUsd": 150.46
}
```

### 2. Retrieve & Convert Transaction

**GET** `/api/transactions/{id}/convert?targetCurrency={currency_string}`

*Note: `targetCurrency` must exactly match the `country_currency_desc` format from the Treasury API, such as `Canada-Dollar`, `Mexico-Peso`, or `United Kingdom-Pound`.*

**Example Request (PowerShell):**

```powershell
Invoke-RestMethod `
  -Method Get `
  -Uri "http://localhost:8080/api/transactions/c1f13b63-8f55-4a25-a1b8-7c3e2f5b4522/convert?targetCurrency=Canada-Dollar"
```

**Response (HTTP 200 OK):**

```json
{
  "id": "c1f13b63-8f55-4a25-a1b8-7c3e2f5b4522",
  "description": "Office Supplies",
  "transactionDate": "2023-11-05",
  "originalAmountUsd": 150.46,
  "exchangeRate": 1.385,
  "convertedAmount": 208.39,
  "targetCurrency": "Canada-Dollar"
}
```

## Running Tests

Run the automated test suite in **PowerShell** using Maven:

```powershell
mvn test
```

Run the full verification build, including JaCoCo coverage checks:

```powershell
mvn verify
```

## Testing Strategy

The test suite is designed to cover the application across multiple layers instead of relying on a single integration-style test:

- **Service tests** validate transaction persistence logic, financial rounding, conversion behavior, missing transaction handling, and Treasury API error handling.
- **Controller tests** use `MockMvc` to verify request validation, HTTP status codes, JSON responses, redirect behavior, and exception mapping for the REST endpoints.
- **Exception handler tests** confirm that expected error responses are returned for business, validation, not-found, and unexpected server errors.
- **Bootstrap, config, and model tests** cover the Spring application entry point, `RestTemplate` bean creation, H2 servlet registration, JPA entity accessors, records, and custom exceptions.

This strategy keeps business logic tested directly while still exercising the web layer behavior that users interact with.

## Test Coverage

The project now uses **JaCoCo** during `mvn verify` and enforces a **minimum 90% line coverage threshold** at the Maven build level.

Current coverage results:

- **Line coverage:** `100.00%`
- **Instruction coverage:** `100.00%`
- **Branch coverage:** `83.33%`

This means the current suite exceeds the requested 90% overall coverage target, and future drops below the configured line coverage threshold will fail the build.
