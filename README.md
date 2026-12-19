# ToDa App Backend

Backend for the ToDa application built as two Spring Boot 3 microservices with separate MySQL databases, database-backed JWT authentication, OTP verification over JavaMail, and inter-service token validation via `RestTemplate`.

## Architecture

```mermaid
flowchart LR
    Client["Client (Postman / Frontend)"] --> UserService["user-service :8081"]
    Client --> TodoService["todo-service :8082"]
    TodoService -->|"GET /api/v1/auth/checkToken (RestTemplate)"| UserService
    UserService --> UserDB[("MySQL: user_db")]
    TodoService --> TodoDB[("MySQL: todo_db")]
    UserService --> SMTP["JavaMail SMTP"]
```

## Tech Stack

- Java 17, Spring Boot 3.3.5, Maven
- Spring Web, Spring Data JPA (Hibernate), MySQL 8
- Spring Security 6, `jjwt` (HS256 JWT), BCrypt
- Spring Mail (`JavaMailSender`)
- Jakarta Bean Validation (`@Valid`)
- Springdoc OpenAPI 3 / Swagger UI
- JUnit 5, Mockito, MockMvc, H2 (test profile)

## Project Structure

```text
toda-backend/
├── database/init.sql            # Creates user_db and todo_db
├── docs/
│   ├── uml-diagrams.md          # UML Class Diagrams for both services
│   └── sequence-diagrams.md     # Sequence Diagrams for all flows
├── postman/
│   ├── ToDa-Backend.postman_collection.json
│   └── ToDa-Local.postman_environment.json
├── user-service/                # Port 8081 (Auth, OTP, JWT, User Profile)
└── todo-service/                # Port 8082 (ToDo CRUD, Search, Pagination)
```

## Prerequisites

- JDK 17
- Maven 3.8+
- MySQL 8

## Setup & Run Locally

### 1. Initialize Databases

Run `database/init.sql` in MySQL (or let the JDBC `createDatabaseIfNotExist=true` option create `user_db` and `todo_db` automatically on startup).

### 2. Environment Variables (Optional Defaults Provided)

| Variable | Default | Used By |
|---|---|---|
| `DB_HOST` | `localhost` | Both |
| `DB_PORT` | `3306` | Both |
| `DB_USERNAME` | `root` | Both |
| `DB_PASSWORD` | `root` | Both |
| `JWT_SECRET` | dev 256-bit key | `user-service` |
| `JWT_EXPIRATION_TIME` | `86400000` (24h) | `user-service` |
| `OTP_EXPIRATION_MINUTES` | `5` | `user-service` |
| `MAIL_HOST` | `smtp.gmail.com` | `user-service` |
| `MAIL_PORT` | `587` | `user-service` |
| `MAIL_USERNAME` | *(empty = logs OTP locally)* | `user-service` |
| `MAIL_PASSWORD` | *(empty)* | `user-service` |
| `USER_SERVICE_URL` | `http://localhost:8081` | `todo-service` |

### 3. Start Services

```bash
cd user-service
mvn spring-boot:run
```

```bash
cd todo-service
mvn spring-boot:run
```

### 4. Swagger UI

- `user-service`: http://localhost:8081/swagger-ui.html
- `todo-service`: http://localhost:8082/swagger-ui.html

## API Reference

### Auth Endpoints (`user-service` — `:8081`)

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Public | Register user (`enabled=false`) and send 5-digit OTP |
| `POST` | `/api/v1/auth/activate?email=` | Header: `OTP` | Verify OTP and enable account |
| `POST` | `/api/v1/auth/regenerate-otp?email=` | Public | Invalidate old OTPs and send a new 5-digit OTP |
| `POST` | `/api/v1/auth/login` | Public | Authenticate enabled user and issue JWT |
| `GET` | `/api/v1/auth/checkToken` | Header: `Authorization` | Validate JWT signature, expiration, DB revocation, and user status |
| `POST` | `/api/v1/auth/forgetPassword` | Email body or JWT | Send password reset OTP |
| `POST` | `/api/v1/auth/changePassword` | Header: `OTP` | Verify OTP, update password, and revoke existing tokens |
| `POST` | `/api/v1/auth/logout` | Bearer JWT | Revoke current JWT token in database |

### User Endpoints (`user-service` — `:8081`)

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `GET` | `/api/v1/users/me` | Bearer JWT | Get current user profile |
| `GET` | `/api/v1/users/search?email=` | Bearer JWT | Search user by email |
| `PUT` | `/api/v1/users/update` | Bearer JWT | Update `name` and `photoUrl` |
| `DELETE` | `/api/v1/users/delete` | Bearer JWT | Verify password and delete account |

### ToDo Endpoints (`todo-service` — `:8082`)

Every endpoint calls `user-service` `/api/v1/auth/checkToken` via `RestTemplate` and scopes data strictly to the authenticated user.

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/v1/todos` | Bearer JWT | Create a ToDo item |
| `GET` | `/api/v1/todos?page=0&size=10&sortBy=id&direction=desc` | Bearer JWT | List current user's ToDos (paginated & sorted) |
| `GET` | `/api/v1/todos/{id}` | Bearer JWT | Get owned ToDo item by ID |
| `GET` | `/api/v1/todos/search?title=&page=0&size=10` | Bearer JWT | Search owned ToDos by title (case-insensitive) |
| `PUT` | `/api/v1/todos/{id}` | Bearer JWT | Update owned ToDo item |
| `PATCH` | `/api/v1/todos/{id}/toggle` | Bearer JWT | Toggle status between `PENDING` and `COMPLETED` |
| `DELETE` | `/api/v1/todos/{id}` | Bearer JWT | Delete owned ToDo item |

## Testing & Postman

Run unit and controller tests (uses H2 in-memory database, no MySQL required):

```bash
cd user-service && mvn test
cd todo-service && mvn test
```

Import both files in `postman/` into Postman and select the **ToDa Local Environment**. Running **Login** automatically saves `{{jwtToken}}`, and running **Create Todo** automatically saves `{{todoId}}`.

## Diagrams

- [UML Class Diagrams](docs/uml-diagrams.md)
- [Sequence Diagrams](docs/sequence-diagrams.md)
