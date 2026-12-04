# Auction Management System

A beginner-friendly **Auction Management System** built with **Java Spring Boot** and **MySQL**.
Users can register, create auctions, place bids, and see the winning bidder once an auction ends.
Built as a simple college mini-project: REST APIs only, no frontend, no microservices.

## Features
- **Users:** register, login, view all users, view a user by ID (passwords are stored hashed with BCrypt).
- **Auctions:** create, view all, view by ID, update, delete, with starting price and end date.
- **Bidding:** place bids, see the highest bid, see bidding history, winner shown once the auction is closed.
- Auctions are **automatically marked CLOSED** after their end date (a scheduler runs every 60 seconds, and
  the GET auction APIs also check the end date).
- Validation + meaningful JSON error messages (`@RestControllerAdvice`).
- Sample users, auctions and bids are inserted automatically on first run.

## Technologies Used
| Area | Technology |
|------|-----------|
| Language | Java 17 |
| Framework | Spring Boot 3.2.5 (Web, Data JPA, Validation) |
| Database | MySQL 8 |
| ORM | Spring Data JPA / Hibernate |
| Build tool | Maven |
| Testing | Postman |

## Prerequisites
1. **JDK 17 or newer**  (`java -version`)
2. **Maven 3.6+** (`mvn -version`). IntelliJ IDEA and VS Code (Extension Pack for Java) can also run the project without a separate Maven install.
3. **MySQL 8** running on `localhost:3306`
4. **Postman** for testing

## Project Structure
```
AuctionManagementSystem
├── pom.xml
├── README.md
├── AuctionManagementSystem.postman_collection.json
└── src/main
    ├── java/com/college/auction
    │   ├── AuctionManagementSystemApplication.java
    │   ├── config       (CORS, password encoder, sample data)
    │   ├── controller   (REST controllers)
    │   ├── dto          (request / response objects)
    │   ├── entity       (User, Auction, Bid, AuctionStatus)
    │   ├── exception    (custom exceptions + GlobalExceptionHandler)
    │   ├── repository   (Spring Data JPA repositories)
    │   └── service      (business logic)
    └── resources/application.properties
```

## Database Configuration
The database `auction_db` is **created automatically**. You only need MySQL running.
Open `src/main/resources/application.properties` and set your MySQL username and password:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/auction_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=root
spring.jpa.hibernate.ddl-auto=update
```

Tables (`users`, `auctions`, `bids`) are created automatically by Hibernate.

Relationships: one **User** has many **Bids**; one **Auction** has many **Bids**
(`bids.user_id` and `bids.auction_id` are foreign keys).

## How to Run
**Using Maven (terminal):**
```bash
cd AuctionManagementSystem
mvn spring-boot:run
```

**Using IntelliJ IDEA:** File > Open > select the `pom.xml` > "Open as Project" > wait for Maven to download dependencies > run `AuctionManagementSystemApplication`.

**Using VS Code:** Open the folder, wait for Java/Maven to load, open `AuctionManagementSystemApplication.java` and click **Run**.

The server starts at **http://localhost:8080**. On the first run you will see
`>>> Sample data inserted (3 users, 4 auctions, 5 bids)` in the console.

## Sample Data (inserted automatically)
| Users | Email | Password |
|-------|-------|----------|
| Alice (id 1) | alice@example.com | password123 |
| Bob (id 2) | bob@example.com | password123 |
| Charlie (id 3) | charlie@example.com | password123 |

| Auction | Status | Notes |
|---------|--------|-------|
| 1 - Vintage Camera | ACTIVE | highest bid 150.00 |
| 2 - Gaming Laptop | ACTIVE | highest bid 550.00 |
| 3 - Antique Wooden Chair | ACTIVE | no bids yet |
| 4 - Classic Wrist Watch | becomes CLOSED | end date already passed; **Bob wins** with 260.00 |

To reset the sample data, drop the database (`DROP DATABASE auction_db;`) and restart the app.

## API Endpoints

### User APIs
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/users/register` | Register a new user |
| POST | `/api/users/login` | Login |
| GET | `/api/users` | Get all users |
| GET | `/api/users/{id}` | Get user by ID |

### Auction APIs
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auctions` | Create an auction |
| GET | `/api/auctions` | Get all auctions |
| GET | `/api/auctions/{id}` | Get auction by ID |
| PUT | `/api/auctions/{id}` | Update an auction |
| DELETE | `/api/auctions/{id}` | Delete an auction (and its bids) |

### Bidding APIs
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/bids/{auctionId}/{userId}` | Place a bid |
| GET | `/api/bids/auction/{auctionId}` | Bidding history (highest first) |
| GET | `/api/bids/highest/{auctionId}` | Current highest bid |

## Sample Requests and Responses
Dates use the format `yyyy-MM-ddTHH:mm:ss`. Change the sample end dates to a **future** date.

### Register user: `POST /api/users/register`
```json
{ "name": "David", "email": "david@example.com", "password": "secret123" }
```
Response `201 Created`:
```json
{ "id": 4, "name": "David", "email": "david@example.com" }
```

### Login: `POST /api/users/login`
```json
{ "email": "alice@example.com", "password": "password123" }
```
Response `200 OK`:
```json
{
  "message": "Login successful",
  "user": { "id": 1, "name": "Alice", "email": "alice@example.com" }
}
```

### Create auction: `POST /api/auctions`
```json
{
  "itemName": "Old Bicycle",
  "description": "Red road bicycle, good condition",
  "startingPrice": 80.00,
  "endDate": "2026-12-31T18:00:00"
}
```
`startDate` is optional (defaults to now). Response `201 Created`:
```json
{
  "id": 5,
  "itemName": "Old Bicycle",
  "description": "Red road bicycle, good condition",
  "startingPrice": 80.00,
  "currentHighestBid": 80.00,
  "startDate": "2026-12-04T10:30:00",
  "endDate": "2026-12-31T18:00:00",
  "status": "ACTIVE"
}
```

### Update auction: `PUT /api/auctions/5`
```json
{
  "itemName": "Old Road Bicycle",
  "description": "Red road bicycle, new tyres",
  "startingPrice": 80.00,
  "endDate": "2027-01-05T18:00:00"
}
```
(The starting price cannot be changed once bids exist, and closed auctions cannot be updated.)

### Place bid: `POST /api/bids/1/3`  (auction 1, user 3)
```json
{ "bidAmount": 200.00 }
```
Response `201 Created`:
```json
{
  "id": 6,
  "bidAmount": 200.00,
  "bidTime": "2026-12-04T10:35:12",
  "userId": 3,
  "userName": "Charlie",
  "auctionId": 1
}
```

### Closed auction with a winner: `GET /api/auctions/4`
```json
{
  "id": 4,
  "itemName": "Classic Wrist Watch",
  "description": "Mechanical wrist watch, leather strap",
  "startingPrice": 200.00,
  "currentHighestBid": 260.00,
  "startDate": "...",
  "endDate": "...",
  "status": "CLOSED",
  "winnerId": 2,
  "winnerName": "Bob"
}
```

### Error response examples
Bid too low: `POST /api/bids/1/3` with `{ "bidAmount": 100 }` gives `400 Bad Request`:
```json
{
  "timestamp": "2026-12-04T10:40:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Your bid must be greater than the current highest bid of 150.00"
}
```
Validation error: registering with an invalid email gives `400 Bad Request`:
```json
{
  "timestamp": "2026-12-04T10:41:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "validationErrors": { "email": "Email format is invalid" }
}
```

| Situation | HTTP status |
|-----------|-------------|
| Validation error, bid too low, auction ended, bad JSON | 400 |
| Wrong email/password | 401 |
| User / auction not found, no bids yet | 404 |
| Email already registered | 409 |

## Business Rules
- Only registered users (valid `userId`) can place bids.
- A bid must be **strictly greater** than the current highest bid. For a new auction, the current highest bid equals the starting price.
- Bidding is rejected after the auction end date (or before its start date).
- Auctions are automatically set to `CLOSED` after the end date; the highest bidder is shown as the winner.

## Testing with Postman
1. Start the application (`mvn spring-boot:run`) and make sure MySQL is running.
2. In Postman choose **Import** and select `AuctionManagementSystem.postman_collection.json` (included in the project). It contains a ready-made request for every endpoint with the sample data.
   Alternatively create requests manually using the endpoint tables above.
3. For POST/PUT requests: **Body > raw > JSON**, and make sure the header `Content-Type: application/json` is set (Postman adds it automatically for raw JSON).
4. Suggested test order:
   1. `GET /api/users` - see the 3 sample users.
   2. `GET /api/auctions` - see the auctions (auction 4 should be `CLOSED` with winner Bob).
   3. `POST /api/bids/1/3` with `{ "bidAmount": 200 }` - succeeds.
   4. Repeat with `{ "bidAmount": 100 }` - fails with the "must be greater" error.
   5. `GET /api/bids/highest/1` and `GET /api/bids/auction/1` - see highest bid and history.
   6. `POST /api/bids/4/1` - fails because auction 4 has ended.
   7. `POST /api/bids/1/999` - fails because the user is not registered.
   8. `POST /api/auctions`, then `PUT` and `DELETE` on the new auction.

## Troubleshooting
- **Access denied for user 'root'** - fix the username/password in `application.properties`.
- **Communications link failure** - MySQL is not running or is on a different port.
- **Port 8080 already in use** - change `server.port` in `application.properties`.
- **Dates rejected** - use `yyyy-MM-ddTHH:mm:ss` and an end date in the future.
