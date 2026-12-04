# Auction Management REST API

A Spring Boot REST API for user accounts, auction creation and discovery, concurrent bidding, and auction results. H2 persists data in a local file; no separate database server is required.

## Features

- Registration and login with BCrypt password hashing and signed JWT access tokens.
- Roles: `ADMIN`, `SELLER`, and `BUYER`; public registration cannot assign `ADMIN`.
- Create, edit (before bidding), cancel, delete, search, filter, sort, and paginate auctions.
- Bid history, highest bid, and the authenticated user's own bid history.
- Auction scheduling: upcoming auctions activate and expired auctions close with their winner recorded.
- Pessimistic auction-row locking and transactional bid creation to serialize concurrent bids.
- Role-protected admin dashboard and user/auction listings.
- Request validation, consistent JSON error bodies, and OpenAPI/Swagger UI.

## Technology

- Java 25, Spring Boot 3.5.7, Maven
- Spring Web, Spring Data JPA, Spring Validation, Spring Security
- H2 file database, JJWT, BCrypt, springdoc OpenAPI
- JUnit 5 and Spring Boot Test

## Architecture

`controller` maps REST requests; `dto` defines validated request and response shapes; `service` contains transactional business logic; `repository` provides JPA queries and the bid lock; `entity` models users, auctions, and bids; `security` handles JWT authentication; `config` configures security, pagination, and API docs; `exception` formats errors consistently.

## Prerequisites

- JDK 25 (`java -version`)
- Network access on first run, so Maven Wrapper can download Maven and Maven can resolve dependencies.
- No globally installed Maven or external database is needed.

## Build and run

From a terminal in this directory:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

The API listens on `http://localhost:8080`. In VS Code, open this folder, install the Java Extension Pack if needed, and run either command in the integrated terminal. The project is also importable as a Maven project.

Configuration can be overridden with environment variables:

| Variable | Default | Description |
|---|---|---|
| `SERVER_PORT` | `8080` | HTTP port |
| `DATABASE_URL` | `jdbc:h2:file:./data/auctiondb;DB_CLOSE_ON_EXIT=FALSE` | JDBC URL |
| `DATABASE_USERNAME` | `sa` | H2 username |
| `DATABASE_PASSWORD` | empty | H2 password |
| `JWT_SECRET` | local-only Base64 secret in properties | Base64-encoded HMAC secret, at least 256 bits |
| `JWT_EXPIRATION_SECONDS` | `3600` | Access-token lifetime |
| `AUCTION_SCHEDULER_DELAY_MS` | `5000` | Delay between lifecycle checks |
| `H2_CONSOLE_ENABLED` | `true` | Local-development H2 console switch |

The checked-in JWT secret is for local development only. Set a unique secret through `JWT_SECRET` in every non-local environment. Do not expose the H2 console or use the development defaults in production.

## Database console

With the server running, open `http://localhost:8080/h2-console` and use:

- JDBC URL: `jdbc:h2:file:./data/auctiondb;DB_CLOSE_ON_EXIT=FALSE`
- User: `sa`
- Password: empty (unless overridden)

The file database is written under `data/` and survives restarts. The local `data/` directory is ignored by Git. Schema changes are managed with Hibernate `ddl-auto=update`.

## Authentication

1. Register at `POST /api/auth/register` with `fullName`, `email`, `password`, and optional role (`BUYER` or `SELLER`). Passwords must have at least 8 characters.
2. Log in at `POST /api/auth/login` with email and password.
3. Send `Authorization: Bearer <accessToken>` on protected requests.
4. Public registration deliberately rejects `ADMIN`. For a local admin account, register the account and promote its database row using the H2 console:

   ```sql
   UPDATE users SET role = 'ADMIN' WHERE email = 'admin@example.com';
   ```

   Log in again to issue a token with the new role. In production, provision administrators through a controlled operator process.

## API endpoints

All responses and error bodies are JSON (except the documented `204` response). List endpoints return `{ "content": [...], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0, "last": true }`. Default page size is 20 and maximum is 100. Auction list/search/status/seller endpoints accept `page`, `size`, `sortBy` (`price`, `endingTime`, `createdAt`, `title`, `id`), and `direction` (`asc`, `desc`).

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register BUYER or SELLER |
| POST | `/api/auth/login` | Public | Authenticate and issue JWT |
| POST | `/api/auctions` | SELLER, ADMIN | Create auction |
| GET | `/api/auctions` | Public | List auctions |
| GET | `/api/auctions/{id}` | Public | Auction details |
| PUT | `/api/auctions/{id}` | Owner, ADMIN | Update before bidding begins |
| DELETE | `/api/auctions/{id}` | Owner, ADMIN | Delete an auction with no bids |
| GET | `/api/auctions/search?keyword=phone` | Public | Search title |
| GET | `/api/auctions/status/{status}` | Public | Filter (`UPCOMING`, `ACTIVE`, `CLOSED`, `CANCELLED`) |
| GET | `/api/auctions/seller/{sellerId}` | Public | List a seller's auctions |
| PUT | `/api/auctions/{id}/cancel` | Owner, ADMIN | Cancel an auction without bids |
| POST | `/api/auctions/{id}/bids` | Authenticated | Place a bid |
| GET | `/api/auctions/{id}/bids` | Public | Auction bid history |
| GET | `/api/auctions/{id}/highest-bid` | Public | Highest bid |
| GET | `/api/bids/my-bids` | Authenticated | Current user's bid history |
| GET | `/api/auctions/{id}/winner` | Public | Winner after closure |
| GET | `/api/auctions/{id}/result` | Public | Final result after closure |
| GET | `/api/users/me` | Authenticated | Current profile |
| GET | `/api/users` | ADMIN | Paginated user list |
| GET | `/api/admin/dashboard` | ADMIN | Summary counts |
| GET | `/api/admin/auctions` | ADMIN | Paginated auction list |
| GET | `/api/admin/users` | ADMIN | Paginated user list |

Swagger UI is at `http://localhost:8080/swagger-ui/index.html`; OpenAPI JSON is at `/v3/api-docs`. Swagger's **Authorize** control accepts the token value; use the `Bearer` scheme documented by the UI.

## Example requests

Register a seller:

```json
{
  "fullName": "Alex Seller",
  "email": "seller@example.com",
  "password": "change-this-password",
  "role": "SELLER"
}
```

Login:

```json
{
  "email": "seller@example.com",
  "password": "change-this-password"
}
```

Create an auction (send the seller JWT):

```json
{
  "productTitle": "Vintage camera",
  "productDescription": "Fully working 35mm camera.",
  "productImageUrl": "https://example.com/camera.jpg",
  "startingPrice": 75.00,
  "startAt": "2027-01-10T12:00:00Z",
  "endAt": "2027-01-17T12:00:00Z"
}
```

Place a bid (send a BUYER or other authenticated user's JWT):

```json
{
  "amount": 82.50
}
```

## Postman

Import the OpenAPI definition from `http://localhost:8080/v3/api-docs` into Postman, or create requests using the endpoint table. Register a seller and buyer, log in with each account, copy each `accessToken`, and set the relevant request's Authorization type to **Bearer Token**. Use seller credentials for auction creation and buyer credentials for bidding. Invalid values return a JSON body containing timestamp, HTTP status, message, request path, and field-level validation errors when applicable.
