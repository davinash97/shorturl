# URL Shortener (`shorturl`)

A Spring Boot REST API for shortening URLs with Base62 tokens, PostgreSQL persistence, JWT authentication, and user profile management.

## Features

- **Base62 short tokens** generated from a PostgreSQL sequence (`url_id_seq`) with collision retries and overflow checks
- **JWT authentication** (`POST /api/v1/auth`, `/login`) with BCrypt password hashing and case-insensitive username normalization
- **User profiles** (`POST`/`GET`/`PUT`/`DELETE /api/v1/user`) with password confirmation for mutations and immediate session/account revocation on delete
- **URL ownership tracking** (`urls.username` records the authenticated creator)
- **URL validation** enforcing `http`/`https` schemes and a 2048-character limit
- **Configurable CORS** supporting `http://localhost:3000` and `http://localhost:6690` out of the box
- **Consistent API envelopes** and centralized error handling via `GlobalExceptionHandler`

## API Endpoints

Success responses use `ApiResponse<T>`: `{ "code": 200, "message": "OK", "response": ... }`  
Error responses use `ErrorResponse`: `{ "code": 400, "message": "..." }`

### Auth

| Method | Path | Auth | Body | Description |
| ------ | ---- | ---- | ---- | ----------- |
| `POST` | `/api/v1/auth` or `/api/v1/auth/register` | Public | `{ "username", "password" }` | Register a new account (`201 Created`, `409 Conflict` if username exists) |
| `POST` | `/api/v1/auth/login` | Public | `{ "username", "password" }` | Authenticate and return a JWT token string (`200 OK`, `401 Unauthorized` on bad credentials) |

### User Profile

All endpoints require `Authorization: Bearer <token>`. Mutations also require the account `password` for confirmation.

| Method | Path | Body | Description |
| ------ | ---- | ---- | ----------- |
| `POST` | `/api/v1/user` | `{ "first_name", "last_name", "password" }` | Create profile for the authenticated user (`201 Created`, `409` if already exists) |
| `GET` | `/api/v1/user` | — | Fetch current user profile (`200 OK`, `404` if not created yet) |
| `PUT` | `/api/v1/user` | `{ "first_name", "last_name", "password" }` | Update current user profile (`200 OK`, `404` if missing) |
| `DELETE` | `/api/v1/user` | `{ "password" }` | Delete profile **and** matching auth account, immediately invalidating issued JWTs (`200 OK`, `404` if missing; existing `urls` rows are kept) |

### URLs

| Method | Path | Auth | Parameters | Description |
| ------ | ---- | ---- | ---------- | ----------- |
| `POST` | `/api/v1/url` | Bearer JWT | Query param `url` | Validate and shorten an HTTP/HTTPS URL, storing the caller's username (`201 Created`, or `200 OK` returning the existing token if that user already shortened the same URL; body contains `{ "token", "longUrl" }`) |
| `GET` | `/{token}` | Public | Path var `token` | Redirect (`302 Found`) to the original URL (`404` if not found, `400` on invalid/overflowing token) |

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.9+ (or use the included `./mvnw` wrapper)
- PostgreSQL 17 (or Docker / Docker Compose)

### Configuration

Copy `config.env` to `.env` and fill in your values:

```bash
cp config.env .env
```

> **Note:** `SPRING_DATASOURCE_URL` should **not** include the `jdbc:` prefix (e.g. `postgresql://localhost:5432/url-shortener`) because `application.properties` prepends `jdbc:`.

| Variable | Default | Description |
| -------- | ------- | ----------- |
| `PORT` | `8080` | Server port |
| `SPRING_DATASOURCE_URL` | *(required)* | Database URL without `jdbc:` prefix |
| `SPRING_DATASOURCE_USERNAME` | *(required)* | PostgreSQL username |
| `SPRING_DATASOURCE_PASSWORD` | *(required)* | PostgreSQL password |
| `JWT_SECRET` | `dev-only-secret-change-in-production` | Signing secret — **override in production** |
| `JWT_EXPIRATION` | `86400000` (24h) | Token TTL in milliseconds |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:6690` | Comma-separated allowed origins |

### Running Locally

```bash
./run        # Build (skip tests) and start with default profile (requires PostgreSQL)
./run dev    # Start with dev profile (debug logging + Spring DevTools)
./run test   # Run unit tests
```

Or directly with Maven:

```bash
./mvnw test
./mvnw spring-boot:run
```

### Running with Docker

```bash
docker compose up --build   # Starts Postgres 17 (with healthcheck) and the backend
```

Or build/run only the app container via the helper script:

```bash
./run docker
```

## Project Structure

```text
src/
├─ main/
│  ├─ java/com/shorturl/
│  │  ├─ auth/        # Registration, login, JWT service, auth filter, auth repository
│  │  ├─ common/      # Config, root controller, ApiResponse, ErrorResponse
│  │  ├─ exception/   # GlobalExceptionHandler and shared exceptions
│  │  ├─ security/    # Spring Security & CORS configuration
│  │  ├─ url/         # UrlController, UrlService, Base62Service, JDBC/memory repos, DB initializer
│  │  └─ user/        # UserController, UserService, User entity & DTOs
│  └─ resources/
│     ├─ application.properties
│     ├─ application-dev.properties
│     └─ banner.txt
└─ test/              # Unit tests for auth, user, url, Base62, and repositories
```

## Database Notes

- `auth` and `users` tables are managed by Spring Data JPA (`hibernate.ddl-auto=update`).
- `url_id_seq` and `urls` are initialized on startup by `DatabaseInitializer` (fails fast if schema init errors).

## Tech Stack

- Java 17
- Spring Boot 4.0.2 (Web MVC, Security, Validation, Data JPA, JDBC)
- PostgreSQL 17
- `jjwt` 0.11.5
- Maven & Docker

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b <branch-name>`)
3. Commit your changes
4. Push the branch and open a Pull Request

## License

GPL License © 2026 Avinash
