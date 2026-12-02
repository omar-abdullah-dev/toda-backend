# ToDa Backend

Backend services for the ToDa application built with Spring Boot, Spring Data JPA, Spring Security (JWT), and MySQL.

## Services

- `user-service` (port `8081`): authentication, OTP verification, JWT validation, and user management (`user_db`).
- `todo-service` (port `8082`): todo item CRUD and search (`todo_db`).

## Requirements

- Java 17
- Maven 3.8+
- MySQL 8

## Run Locally

1. Create the databases using `database/init.sql` (or let MySQL auto-create them on startup).
2. Configure `DB_USERNAME` and `DB_PASSWORD` environment variables if needed (default: `root` / `root`).
3. Start each service:

```bash
cd user-service
mvn spring-boot:run
```

```bash
cd todo-service
mvn spring-boot:run
```
