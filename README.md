# Orders API
 
A REST API for managing orders, built with Spring Boot and PostgreSQL. It supports creating, retrieving, filtering, paginating, updating the status of, totaling, and deleting orders, with strict input validation and consistent error responses.
 
## Features
 
- Create an order (initial status is always `PENDING`)
- Get an order by ID
- List orders with optional status filter, pagination, and sorting (by `amount` or `createdAt`)
- Update an order's status, following a fixed set of transition rules
- Compute the total amount of all orders with a given status
- Delete an order
- Request validation and uniform JSON error responses
- Interactive API documentation (Swagger UI)
- Automated tests (integration and unit)
- Docker support (app + PostgreSQL with one command)
## Tech stack
 
- Java 21
- Spring Boot 4.2 (Web, Data JPA, Validation)
- PostgreSQL
- Maven
- springdoc-openapi (Swagger UI)
- JUnit 5, Mockito, MockMvc
- Docker and Docker Compose
## Business rules
 
Order statuses: `PENDING`, `COMPLETED`, `CANCELLED`.
 
- `PENDING` can become `COMPLETED` or `CANCELLED`.
- `COMPLETED` and `CANCELLED` are final: they cannot change to any other status (`409 Conflict`).
- Updating to the same status the order already has is a no-op: nothing is written to the database and `updatedAt` stays unchanged.
- `id`, `createdAt`, and `updatedAt` are managed by the application and cannot be set by the client.
## Requirements
 
- Docker Desktop, to run with Docker (recommended), or
- JDK 21, Maven, and a local PostgreSQL instance, to run without Docker
## Getting started
 
### Option 1: Run with Docker (recommended)
 
From the project root:
 
```
docker compose up --build
```
 
The first run takes a few minutes while images and dependencies are downloaded. The app is ready when the log shows `Started OrdersApplication`.
 
- API: `http://localhost:8084/api/v1/orders`
- Swagger UI: `http://localhost:8084/swagger-ui/index.html`
- PostgreSQL from your machine (DBeaver, pgAdmin, psql): `localhost:5433`, database `orders_db`, user `postgres`, password `secret`
Useful commands:
 
| Command | Description |
|---|---|
| `docker compose up -d --build` | Start in the background |
| `docker compose logs -f app` | Follow the application logs |
| `docker compose ps` | Show container status |
| `docker compose stop` | Stop the containers (data is kept) |
| `docker compose down` | Remove the containers (data stays in the volume) |
| `docker compose down -v` | Remove the containers and the database volume |
| `docker compose up -d --build app` | Rebuild and restart only the application |
| `docker compose exec db psql -U postgres -d orders_db` | Open a SQL shell in the database container |
 
### Option 2: Run locally without Docker
 
1. Create the database:
```
psql -U postgres -c "CREATE DATABASE orders_db ENCODING 'UTF8' TEMPLATE template0;"
```
 
2. Configure `src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/orders_db
spring.datasource.username=postgres
spring.datasource.password=YOUR_PASSWORD
spring.jpa.hibernate.ddl-auto=update
server.port=8084
```
 
3. Start the application:
```
mvn spring-boot:run
```
 
Tables are created automatically on first start. Stop the app with `Ctrl+C`.
 
## Configuration
 
Spring Boot maps environment variables to properties, so the same settings can be overridden without changing code:
 
| Variable | Description | Docker default |
|---|---|---|
| `SPRING_DATASOURCE_URL` | JDBC URL | `jdbc:postgresql://db:5432/orders_db` |
| `SPRING_DATASOURCE_USERNAME` | Database user | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Database password | `secret` |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Schema management | `update` |
| `SERVER_PORT` | HTTP port | `8084` |
 
The credentials above are for local development only. Never commit real passwords.
 
## API reference
 
Base path: `/api/v1/orders`. The full interactive reference is available in Swagger UI.
 
| Method | Path | Description | Success | Errors |
|---|---|---|---|---|
| POST | `/api/v1/orders` | Create an order | `201` | `400` |
| GET | `/api/v1/orders/{id}` | Get an order by ID | `200` | `400`, `404` |
| GET | `/api/v1/orders` | List orders (filter, paginate, sort) | `200` | `400` |
| PATCH | `/api/v1/orders/{id}/status?status=...` | Update order status | `200` | `400`, `404`, `409` |
| GET | `/api/v1/orders/total?status=...` | Total amount for a status (`0` if none) | `200` | `400` |
| DELETE | `/api/v1/orders/{id}` | Delete an order | `204` | `400`, `404` |
 
### Create an order
 
```
curl -X POST http://localhost:8084/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"customerName":"John Doe","amount":149.99}'
```
 
Response (`201 Created`):
 
```json
{
  "id": 1,
  "customerName": "John Doe",
  "amount": 149.99,
  "status": "PENDING",
  "createdAt": "2026-12-01T19:25:28.806794",
  "updatedAt": "2026-12-01T19:25:28.806794"
}
```
 
 
### List orders
 
```
GET /api/v1/orders?status=COMPLETED&page=0&size=10&sort=amount,desc
```
 
| Parameter | Rules | Default |
|---|---|---|
| `status` | Optional, one of the defined statuses | none (all orders) |
| `page` | Integer, minimum 0 | `0` |
| `size` | Integer, between 1 and 100 | `10` |
| `sort` | `amount` or `createdAt`, direction `asc` or `desc` | `createdAt,desc` |
 
The response contains `content`, `page`, `size`, `totalElements`, and `totalPages`.
 
### Update status
 
```
PATCH /api/v1/orders/1/status?status=COMPLETED
```
 
### Total by status
 
```
GET /api/v1/orders/total?status=COMPLETED
```
 
Returns a single number (for example `449.97`), computed in the database over all orders with that status, regardless of how many there are.
 
## Validation and error handling
 
All errors share one JSON format:
 
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "details": ["customerName: customerName must not be blank"],
  "timestamp": "2026-12-01T19:25:28.806"
}
```
 
| Situation | HTTP status |
|---|---|
| `customerName` blank, `amount` missing or not strictly positive | 400 |
| Malformed JSON body | 400 |
| Invalid ID (non-numeric, zero, or negative) | 400 |
| Unknown status value | 400 |
| Invalid pagination or sort parameters | 400 |
| Order not found | 404 |
| Disallowed status transition | 409 |
| Unsupported HTTP method | 405 |
| Unexpected server error (details are logged, not returned) | 500 |
 
## Testing
 
```
mvn test
```
 
Integration tests run against a separate database so they never touch development data. Create it once:
 
```
psql -U postgres -c "CREATE DATABASE orders_db_test ENCODING 'UTF8' TEMPLATE template0;"
```
 
and provide `src/test/resources/application-test.properties`:
 
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/orders_db_test
spring.datasource.username=postgres
spring.datasource.password=YOUR_PASSWORD
spring.jpa.hibernate.ddl-auto=create-drop
```
 
Covered scenarios:
 
- Creating a valid order
- Creating an order with invalid data
- Updating status correctly
- Changing the status of an order that is already in a final status
- Retrieving a non-existent order
- Updating to the same status leaves `updatedAt` unchanged
- Deleting an existing and a non-existent order
Reports are written to `target/surefire-reports`.
 
## Project structure

  
  ![alt text](AdobeExpressPhotos_761e98b4154a47f59b083f2a28380f99_CopyEdited.png)

```
src/main/java/com/example/orders/orders
├── OrderController            REST endpoints
├── OrdersService              Business logic and transition rules
├── OrderRepository            Spring Data JPA repository
├── Orders                     JPA entity and Status enum
├── errors                     Maps exceptions to HTTP responses
└── dto                        Request and response objects
 ```

