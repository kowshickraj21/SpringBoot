# Auction Management System (Spring Boot)

A simple auction REST API built with Spring Boot 3, Spring Data JPA and an H2 in-memory database.

## Run

Requirements: Java 17+, Maven 3.8+

    mvn spring-boot:run

The API runs at http://localhost:8080

H2 console: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:auctiondb`, user `sa`, empty password)

## Endpoints

| Method | URL                          | Description                |
|--------|------------------------------|----------------------------|
| POST   | /api/auctions                | Create an auction          |
| GET    | /api/auctions                | List all auctions          |
| GET    | /api/auctions/{id}           | Get one auction            |
| POST   | /api/auctions/{id}/bids      | Place a bid                |
| GET    | /api/auctions/{id}/bids      | List bids (highest first)  |
| PUT    | /api/auctions/{id}/close     | Close an auction           |

## Sample requests

Create an auction:

    curl -X POST http://localhost:8080/api/auctions \
      -H "Content-Type: application/json" \
      -d '{"title":"Vintage Watch","description":"1960s mechanical watch","startingPrice":100.00,"endTime":"2030-12-31T18:00:00"}'

Place a bid:

    curl -X POST http://localhost:8080/api/auctions/1/bids \
      -H "Content-Type: application/json" \
      -d '{"bidderName":"Alice","amount":150.00}'

Close an auction:

    curl -X PUT http://localhost:8080/api/auctions/1/close

## Business rules

- A bid must be higher than the current price (which starts at the starting price).
- Bids are rejected once an auction is closed or its end time has passed.
- Invalid input returns 400; unknown auction IDs return 404.

## Notes

Data is stored in memory and resets on restart. To persist data, switch the datasource to MySQL/PostgreSQL in `application.properties`.
