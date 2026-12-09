# Cinema Booking System API (CBS)

Backend REST API for managing movies, cinemas, rooms, seats, showtimes, and reservations.

## Objective

Provide a secure and consistent API for the cinema booking flow, focused on:

- authentication/authorization by role (`ADMIN`, `CUSTOMER`)
- reservation business rules (states, expiration, conflicts)
- relational persistence with versioned migrations
- endpoint documentation for UI integration

## Main features

- JWT authentication (`/api/auth/login`, `/api/auth/register`)
- Administrative catalog CRUD (movies, cinemas, rooms, seats, showtimes)
- Public `GET` access to `movies`, `showtimes`, `cinemas`, and `rooms`
- Reservation creation, confirmation, cancellation, and expiration
- Protection against duplicate seat bookings per showtime (DB constraint + conflict handling)

## Technology stack

- Java 17
- Spring Boot 4 (Web MVC, Security, Validation, Actuator)
- Spring Data JPA + Hibernate
- PostgreSQL (dev/prod) and H2 (tests)
- Liquibase (schema + seed)
- OpenAPI/Swagger (springdoc)
- Maven + JUnit/Mockito

## Requirements

- JDK 17+
- Maven Wrapper (`./mvnw` included)
- Database configured through environment variables

## Configuration

Main properties are defined in `src/main/resources/application.properties`.

Relevant variables:

- `JWT_SECRET`
- `JWT_EXPIRATION_MS`
- `RESERVATION_EXPIRATION_MINUTES` (default: `10`)
- `RESERVATION_EXPIRATION_SCHEDULER_DELAY_MS` (default: `60000`)
- `CORS_ALLOWED_ORIGIN_DEV` (default: `http://localhost:5173`)
- `CORS_ALLOWED_ORIGIN_STAGING`
- `CORS_ALLOWED_ORIGIN_PROD`

Profiles:

- `dev`: uses properties from `application-dev.properties` and Liquibase `dev` context
- `test`: uses properties from `application-test.properties` and Liquibase `test` context

## Run locally

```bash
cd /Users/ctw04252/Desktop/github/cbs/cinema-booking-system-api
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Local API base URL: `http://localhost:8090`

## Tests

Run the full suite:

```bash
cd /Users/ctw04252/Desktop/github/cbs/cinema-booking-system-api
./mvnw -q test
```

Run a specific test:

```bash
cd /Users/ctw04252/Desktop/github/cbs/cinema-booking-system-api
./mvnw -q -Dtest=UserControllerTest test
```

## UI integration

- Expected UI repository: `cinema-booking-system-ui`
- Configure `VITE_API_URL=http://localhost:8090` in the UI `.env`

## Date-time convention

- API response date-time fields are emitted in UTC (`Z`), using ISO-8601 offset format.
- Internally, date-times are persisted as local timestamps but mapped to UTC for API contracts.
- UI clients should treat these values as UTC instants and render in user-local timezone.

## Hosting configuration (demo-ready)

Use production profile settings in hosted environments:

- `SPRING_PROFILES_ACTIVE=prod`
- `PORT` provided by your hosting platform (API reads `server.port=${PORT:8090}`)
- `PROD_DB_URL`, `PROD_DB_USERNAME`, `PROD_DB_PASSWORD`
- `JWT_SECRET`, `JWT_EXPIRATION_MS`
- `CORS_ALLOWED_ORIGIN_PROD` set to the real UI URL

For portfolio demos, keep production data empty and use development seed data only in non-prod environments.

## OpenAPI and Insomnia collection

- Swagger UI: `http://localhost:8090/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8090/v3/api-docs`
- Insomnia collection: `docs/cinema-insomnia.json`

## Additional documentation

- Architecture: `docs/architecture.md`
- Business rules: `docs/business-rules.md`
- Data model diagram: `docs/diagrams/data-model.png`

## Known limitations

- Technical showcase project, not production-ready for real payments.
- No server-side JWT revocation after logout.
- Production operation requires additional hardening (full observability, secret management, and abuse protection).

