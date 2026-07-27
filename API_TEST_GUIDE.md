# SynBank — API Test Guide

Base URL: http://localhost:8080

## Authentication Flow

Every endpoint except signup and login requires a JWT token.

### Step 1: Sign up
POST /auth/signup
{
  "name": "Mohan",
  "email": "mohan@example.com",
  "password": "password123"
}

Response:
{
  "token": "eyJhbG...",
  "type": "Bearer",
  "expiresIn": 86400000
}

Copy the token value.

### Step 2: Set token in Postman
For ALL subsequent requests:
  - Go to Authorization tab
  - Type: Bearer Token
  - Paste the token

OR set it once at the collection level:
  - Click on your collection name
  - Authorization tab -> Bearer Token -> paste token
  - All requests in the collection inherit it

### Step 3: Login (for returning users)
POST /auth/login
{ "email": "mohan@example.com", "password": "password123" }
-> returns a fresh token

---

## Account Operations (token required)

### Create account
POST /accounts
{ "ownerName": "Mohan", "accountType": "SAVINGS" }
-> account is linked to your user. Copy the accountNumber (ACC-...) and id.

### Get account details
GET /accounts/{id}
-> only works if you own this account

### Check balance
GET /accounts/{id}/balance
-> storedBalance, ledgerBalance, matches

---

## Money Operations (token required, must own account)

### Deposit
POST /transactions/deposit
{ "accountNumber": "ACC-...", "amount": 1000, "remarks": "opening deposit" }

### Transfer
POST /transactions/transfer
{
  "fromAccountNumber": "ACC-...",
  "toAccountNumber": "ACC-...",
  "amount": 300,
  "remarks": "rent"
}
Note: you must own the FROM account. The TO account can belong to anyone.

### Withdraw
POST /transactions/withdraw
{ "accountNumber": "ACC-...", "amount": 100, "remarks": "atm" }

---

## Transaction History (paginated)
GET /accounts/{id}/transactions?limit=5
GET /accounts/{id}/transactions?limit=5&cursor={nextCursor from previous response}

---

## Security Tests

### Without token -> 401
Send any request without the Authorization header.
Expected: 401 Unauthorized

### Wrong user's account -> 403
Sign up a second user, try to access the first user's account.
Expected: { "status": 403, "error": "Access denied: you don't own this account" }

### Rate limiting still works
Send 11 transfers from the same account -> 11th returns 429.

---

## Quick Seed Flow
1. POST /auth/signup (user 1: mohan)
2. POST /accounts (savings, copy accountNumber)
3. POST /accounts (checking, copy accountNumber)
4. POST /transactions/deposit 1000 into savings
5. POST /transactions/transfer 300 savings -> checking
6. POST /transactions/withdraw 100 from savings
7. GET /accounts/{id}/balance -> matches: true
8. GET /accounts/{id}/transactions?limit=3 -> paginated
