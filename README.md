# Social Media Platform

A complete microservices-based social media platform built with Spring Boot and React.

## Architecture

- **Auth Service** (port 8081): JWT authentication, user registration/login
- **User Service** (port 8082): User profiles, follow/unfollow
- **Post Service** (port 8083): Create posts, image upload to MinIO
- **Feed Service** (port 8084): Fan-out on write, cursor-based feed
- **Notification Service** (port 8085): Event-driven notifications
- **API Gateway** (port 8080): Routing, JWT validation
- **Frontend** (port 3000): React + TypeScript + Vite

## Quick Start

### Prerequisites
- Docker & Docker Compose
- Java 17+ (for local development)
- Node.js 18+ (for frontend development)

### Run with Docker Compose

```bash
# Generate JWT keys
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/jwt-private.key
openssl pkey -in keys/jwt-private.key -pubout -out keys/jwt-public.key

# Build and start all services
docker-compose up --build

# Services will be available at:
# Frontend: http://localhost:3000
# API Gateway: http://localhost:8080
# MinIO Console: http://localhost:9001 (minioadmin/minioadmin)
```

### Local Development

**Backend:**
```bash
cd backend/auth-service && mvn spring-boot:run
cd backend/user-service && mvn spring-boot:run
# ... repeat for each service
```

**Frontend:**
```bash
cd frontend
npm install
npm run dev
```

## API Endpoints (via API Gateway)

The caller is always taken from the verified access token. No endpoint accepts a user id for "who am I".

Every path starts with `/api/v1`. Errors are always `application/problem+json` (RFC 7807): `type`, `title`, `status`, `detail` and a stable `code` such as `validation_failed`, `not_found` or `forbidden`; validation errors add an `errors` list with each field. Each service publishes its OpenAPI spec at `/v3/api-docs` and Swagger UI at `/swagger-ui.html`.

### Auth
- `POST /api/v1/auth/register` - Register (sets the session cookies)
- `POST /api/v1/auth/login` - Login (sets the session cookies)
- `POST /api/v1/auth/refresh` - New access token; rotates the refresh token
- `POST /api/v1/auth/logout` - Ends the session (revokes the refresh token)
- `GET /api/v1/auth/me` - The logged-in user

Sessions use two httpOnly cookies: a 15-minute RS256 access token (`JWT_TOKEN`) and a 14-day opaque refresh token (`REFRESH_TOKEN`, only sent to `/api/v1/auth`). Login, register and refresh are limited to 5 requests per minute per IP.

### Users
- `GET /api/v1/users/me` - Your profile
- `GET /api/v1/users/{id}` - A profile (`isFollowing` is relative to you)
- `GET /api/v1/users/{id}/followers` - Followers
- `POST /api/v1/users/{id}/follow` - Follow
- `DELETE /api/v1/users/{id}/follow` - Unfollow

### Posts
- `POST /api/v1/posts` - Create a post as you (multipart: `post` JSON + optional `image`, JPEG/PNG/WebP/GIF up to 5 MB)
- `GET /api/v1/posts/{id}` - One post
- `GET /api/v1/posts/user/{userId}?lastPostId=X&limit=20` - A user's posts (keyset pagination)
- `DELETE /api/v1/posts/{id}` - Delete your own post (403 for anyone else's)

### Feed
- `GET /api/v1/feed?lastFeedItemId=Y&limit=20` - Your feed

### Notifications
- `GET /api/v1/notifications?lastNotificationId=Y&limit=20` - Your notifications

Writes to users and posts are limited to 60 requests per minute per user. See [docs/adr/001-authentication.md](docs/adr/001-authentication.md) for the design.

## Features

- JWT authentication with httpOnly cookies
- Fan-out on write for feed generation
- Event-driven architecture with Kafka: a transactional outbox (no lost or phantom events), an envelope with `eventId` on every message, consumers that apply each event once, and dead-letter topics with a [replay runbook](docs/runbooks/dlt-replay.md). See [ADR 003](docs/adr/003-outbox-and-idempotency.md).
- Redis caching for frequently accessed data
- Cursor-based pagination for feeds
- Image upload with MinIO (S3-compatible)
- Responsive React frontend with Tailwind CSS
- Dark mode support
- Health checks with Spring Actuator

## Technology Stack

**Backend:**
- Java 17, Spring Boot 3.2, Spring Security
- Spring Data JPA, PostgreSQL
- Spring Kafka, Redis
- MinIO for object storage
- JWT (RSA)

**Frontend:**
- React 18, TypeScript, Vite
- Tailwind CSS, React Query
- React Router, Axios

**Infrastructure:**
- Docker, Docker Compose
- PostgreSQL (5 separate containers)
- Kafka + Zookeeper
- Redis, MinIO, Nginx
