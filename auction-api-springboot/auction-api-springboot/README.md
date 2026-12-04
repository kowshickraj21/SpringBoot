# Auction API (Spring Boot)

REST API for online auctions built with **Spring Boot 3**, **Spring Security (JWT)**, **Spring Data JPA** and **H2 / PostgreSQL**.

## Features
- Register / login with JWT bearer tokens (BCrypt passwords)
- Create, search, edit and cancel auctions
- Bidding rules enforced: starting price, minimum increment, no self-bidding, no bids after end time
- Pessimistic row locking so simultaneous bids on one auction can't corrupt the price
- Close an auction after it ends and fetch the winner
- Swagger UI at `/swagger-ui.html`
- Integration tests (MockMvc), Dockerfile, docker-compose (with PostgreSQL), GitHub Actions CI

## Requirements
Java 17+ and Maven 3.9+

## Run
```bash
mvn spring-boot:run
```
API: http://localhost:8080 - Swagger UI: http://localhost:8080/swagger-ui.html

By default it uses an H2 file database in `./data` (no setup needed).

## Test
```bash
mvn test
```

## Endpoints
| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/auth/register` | - | Create account |
| POST | `/auth/login` | - | JSON `{username, password}` (username or email) -> `accessToken` |
| GET | `/auth/me` | yes | Current user |
| POST | `/auctions` | yes | Create auction |
| GET | `/auctions` | - | List/search: `q`, `status` (ACTIVE/CLOSED/CANCELLED), `sellerId`, `openOnly`, `page`, `size` |
| GET | `/auctions/{id}` | - | Details incl. current price, bid count |
| PATCH | `/auctions/{id}` | seller | Edit title/description (only before bids) |
| DELETE | `/auctions/{id}` | seller | Cancel (only before bids) |
| POST | `/auctions/{id}/bids` | yes | Place bid `{amount}` |
| GET | `/auctions/{id}/bids` | - | Bid history, highest first |
| POST | `/auctions/{id}/close` | seller | Finalise after end time |
| GET | `/auctions/{id}/result` | - | Winner + winning amount |

Send the token as `Authorization: Bearer <token>`.

## Example
```bash
curl -X POST localhost:8080/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"alice","email":"alice@example.com","password":"password123"}'

TOKEN=$(curl -s -X POST localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"password123"}' | sed 's/.*"accessToken":"\([^"]*\)".*/\1/')

curl -X POST localhost:8080/auctions -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"title":"Vintage Watch","startingPrice":100.00,"minIncrement":5,"endTime":"2030-01-01T12:00:00Z"}'
```

## Configuration (environment variables)
| Variable | Default |
|---|---|
| `JWT_SECRET` | dev value (>= 32 chars) - **change in production** |
| `JWT_EXPIRATION_MINUTES` | `60` |
| `DB_URL` | `jdbc:h2:file:./data/auctiondb` |
| `DB_USER` / `DB_PASSWORD` | `sa` / empty |

### PostgreSQL
```bash
JWT_SECRET=your-long-random-secret docker compose up --build
```
or set `DB_URL=jdbc:postgresql://localhost:5432/auction`, `DB_USER`, `DB_PASSWORD`.

## Project layout
```
src/main/java/com/example/auction/
  AuctionApplication.java
  config/      SecurityConfig, JwtService, JwtAuthFilter
  entity/      User, Auction, Bid, AuctionStatus
  repository/  UserRepository, AuctionRepository, BidRepository
  dto/         request/response records
  service/     AuthService, AuctionService (business rules)
  controller/  AuthController, AuctionController
  exception/   ApiException, GlobalExceptionHandler
src/test/java/.../AuctionApiTest.java
```

## Ideas for next steps
Flyway migrations, WebSocket live bids, auto-bidding, anti-sniping time extension, scheduled job to auto-close ended auctions, roles/admin.
