# Shared REST API & JSON Contract (Phase 0 Agreement)

This document defines the agreed JSON HTTP API contract between **Part 2** (`BankingServer.java`, `http://localhost:8080`) and **Part 3** (`src/main/resources/web/{login,dashboard,admin}.html`).

## Base URL & Seeded Demo Accounts

* **Base URL:** `http://localhost:8080`
* **Static Web Root:** `src/main/resources/web/`
* **Seeded Accounts:**
  * `ACC-1001` — Verified (`balance: 1500.00`, `creditScore: 720`)
  * `ACC-1002` — Unverified (`balance: 0.00`, `creditScore: 650`)
  * `ACC-1003` — Suspended (`balance: 800.00`, `creditScore: 680`)
  * `ACC-1004` — Closed (`balance: 250.00`, `creditScore: 550`)

## Endpoints

| Endpoint | Method | Request Body (JSON) | Response Body (JSON) |
| :--- | :---: | :--- | :--- |
| `/api/login` | `POST` | `{ "clientId": "ACC-1001", "password": "pass1234", "role": "Client" }` | `{ "success": true, "redirect": "/dashboard.html?account=ACC-1001", "error": null }` |
| `/api/accounts` | `GET` | — | `[ { "accountNumber": "ACC-1001", "clientName": "...", "balance": 1500.0, "status": "Verified", "creditScore": 720 } ]` |
| `/api/accounts/{accNo}` | `GET` | — | `{ "accountNumber": "ACC-1001", "clientName": "...", "balance": 1500.0, "status": "Verified", "creditScore": 720, "statement": [] }` |
| `/api/transactions/deposit` | `POST` | `{ "accountNumber": "ACC-1001", "amount": 200.0 }` | `{ "success": true, "message": "Deposit successful", "balance": 1700.0 }` |
| `/api/transactions/withdraw` | `POST` | `{ "accountNumber": "ACC-1001", "amount": 100.0 }` | `{ "success": true, "message": "Withdrawal successful", "balance": 1600.0 }` |
| `/api/transactions/transfer` | `POST` | `{ "sourceAccount": "ACC-1001", "targetAccount": "ACC-1002", "amount": 250.0 }` | `{ "success": true, "message": "Transfer successful", "balance": 1350.0 }` |
| `/api/admin/transition` | `POST` | `{ "accountNumber": "ACC-1001", "trigger": "Violation" }` | `{ "success": true, "oldStatus": "Verified", "newStatus": "Suspended", "message": "..." }` |
| `/api/admin/audit-log` | `GET` | — | `[ { "timestamp": "...", "accountNumber": "ACC-1001", "trigger": "Violation", "oldStatus": "Verified", "newStatus": "Suspended" } ]` |

## Exact Validation Error Strings

* **Login:**
  * Blank Client ID: `Client ID cannot be blank.`
  * Invalid Client ID format (`^ACC-\d{4}$`): `Invalid format. Expected format: ACC-XXXX.`
  * Password `< 4` chars: `Password must be at least 4 characters long.`
  * Password `> 8` chars: `Password cannot exceed 8 characters.`
  * Password non-alphanumeric (`[^a-zA-Z0-9]`): `Password must contain alphanumeric characters only.`
  * Missing role: `Please select a user role.`
* **Transfer:**
  * Failure: `Transfer failed: Check status, balance, or transfer limit ($1,000.00)`
* **Credit Score Check (TDD):**
  * Out-of-range (`< 300` or `> 850`): `Invalid credit score. Score must be between 300 and 850.`
  * High-value (`> $500.00`) with score `< 600`: `Transaction denied: Credit score below 600 threshold for high-value requests.`
