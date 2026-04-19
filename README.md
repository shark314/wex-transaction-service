# WEX Purchase Transaction & Currency Conversion API

A production-ready RESTful service built with **Java 25** and **Spring Boot 4.0.5** that allows users to store purchase transactions and retrieve them converted into various global currencies using the official[Treasury Reporting Rates of Exchange API](https://fiscaldata.treasury.gov/datasets/treasury-reporting-rates-exchange/treasury-reporting-rates-of-exchange).

## Features & Requirements Met

- **Requirement 1:** Stores purchase transactions with an ID (UUID), Description (Max 50 chars), Date, and Amount (Positive, rounded to nearest cent).
- **Requirement 2:** Retrieves the transaction converted to a requested currency.
- **Modern Java Architecture:**
  - Utilizes **Java 25 Records** for immutable Data Transfer Objects (DTOs), entirely removing boilerplate code.
  - Utilizes **Lombok** exclusively for JPA Entity mapping (`@Builder`, `@Getter`, `@Setter`) where mutability and zero-argument constructors are required by Hibernate.
- **Conversion Logic:** Matches the exact purchase date OR looks back up to 6 months for the closest exchange rate. Sorts by `-record_date` to ensure the most recent rate prior to the purchase date is used.
- **Production Readiness:** Centralized Exception Handling (`@ControllerAdvice`), REST standards (proper HTTP status codes), Mocked external API tests via `MockRestServiceServer`, declarative data validation, and an in-memory database configuration (Zero installation required).

## Edge Cases Handled Successfully

1. **Description Validation:** Rejects descriptions longer than 50 characters (HTTP 400).
2. **Amount Constraints:** Rejects negative and zero values. Automatically rounds trailing decimal inputs properly using `RoundingMode.HALF_UP` to ensure strict financial precision.
3. **No Target Currency Found:** If the Treasury API returns no data within 6 months of the `purchaseDate`, gracefully intercepts the response and returns an HTTP 400 with a custom error message explicitly stating the failure reason.
4. **Treasury API Latency/Failure:** Caught via standard Exception blocks and relays a safe fallback HTTP error without crashing the server.
5. **Exact Match Not Required:** Leverages Treasury API filtering (`record_date:lte` and `record_date:gte`) to reliably handle dates occurring between Treasury publishing cycles.

## Technology Stack

- Java 25 (LTS)
- Spring Boot 4.0.5 (Spring Web, Spring Data JPA, Spring Validation)
- H2 In-Memory Database (No installation needed)
- Lombok
- JUnit 5 & MockRestServiceServer for automated testing

## Getting Started

### Prerequisites

Make sure you have **Java 25** installed on your machine.

### Run the Application

Navigate to the root directory (where the `pom.xml` is located) and run:

```bash
# Mac/Linux
./mvnw spring-boot:run

# Windows
mvnw.cmd spring-boot:run
```

The application will start on `http://localhost:8080`.

### Database Access

You can view the in-memory H2 database via a web browser:

- **URL:** `http://localhost:8080/h2-console`
- **JDBC URL:** `jdbc:h2:mem:wexdb`
- **User:** `sa`
- **Password:** *(leave empty)*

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

*Note: `amountUsd` will be automatically rounded to 150.46 upon saving.*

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

*Note: `targetCurrency` must exactly match the `country_currency_desc` format from the Treasury API (e.g., `Canada-Dollar`, `Mexico-Peso`, `United Kingdom-Pound`).*

**Example Request:**

```bash
curl -X GET "http://localhost:8080/api/transactions/c1f13b63-8f55-4a25-a1b8-7c3e2f5b4522/convert?targetCurrency=Canada-Dollar"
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

Run the automated test suite using Maven:

```bash
# Mac/Linux
./mvnw test

# Windows
mvnw.cmd test
```
