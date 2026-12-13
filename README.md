# Bank API

A backend-only REST API for bank customers, accounts, and transactions. Built with
Java 17, Spring Boot 3, Spring Data JPA, MySQL, and Maven.

## Setup

1. Install Java 17, Maven, and MySQL 8.
2. Create the database and an application user in the MySQL client:

   ```sql
   CREATE DATABASE bank_api CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
   CREATE USER 'bank_app'@'localhost' IDENTIFIED BY 'replace-with-a-strong-password';
   GRANT ALL PRIVILEGES ON bank_api.* TO 'bank_app'@'localhost';
   ```

3. Configure these environment variables. `JWT_SECRET` must be at least 32 bytes.
   Never commit real credentials or signing secrets.

   ```powershell
   $env:DB_URL = "jdbc:mysql://localhost:3306/bank_api"
   $env:DB_USERNAME = "bank_app"
   $env:DB_PASSWORD = "replace-with-your-database-password"
   $env:JWT_SECRET = "replace-with-a-random-secret-at-least-32-bytes"
   ```

   The application initializes tables and sample customer/account rows from
   `src/main/resources/schema.sql` on startup.

## Run

From the project directory:

```powershell
mvn spring-boot:run
```

The API listens on `http://localhost:8080`. Register and log in to receive a
bearer token; include it as `Authorization: Bearer <accessToken>` on protected
routes.

## Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/auth/register` | Register a customer and user |
| POST | `/api/auth/login` | Authenticate and receive a JWT |
| POST, GET | `/api/customers` | Create customer (admin); list customers (paginated, admin) |
| GET, PUT, DELETE | `/api/customers/{id}` | Read, update, or delete customer (admin) |
| POST | `/api/accounts` | Open an account |
| GET, PUT, DELETE | `/api/accounts/{id}` | Read, update, or close/delete an account |
| POST | `/api/transactions/deposit` | Deposit funds |
| POST | `/api/transactions/withdraw` | Withdraw funds |
| POST | `/api/transactions/transfer` | Transfer between accounts |
| GET | `/api/accounts/{id}/transactions` | Paginated statement; optional `from`, `to`, `type` |

Admins can manage all resources. Customers can access only their own accounts
and transactions. Account and transaction routes require a bearer token.

## Example requests

Register a customer; response includes a token and `customerId`:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"change-this-password","customer":{"fullName":"Alice Example","email":"alice@example.test"}}'
```

Log in to obtain a token:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"change-this-password"}'
```

Deposit into an account using the returned token and an account ID:

```bash
curl -X POST http://localhost:8080/api/transactions/deposit \
  -H "Authorization: Bearer <accessToken>" \
  -H "Content-Type: application/json" \
  -d '{"accountId":1,"amount":250.00}'
```

## Design decisions

- `@Transactional` keeps balance changes and their ledger records atomic.
- Pessimistic write locks serialize updates to accounts; transfers acquire locks
  in ascending account-ID order to reduce deadlocks.
- Request and response DTOs keep persistence entities out of the public API.
