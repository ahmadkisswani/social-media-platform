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

### Auth
- `POST /api/auth/register` - Register new user
- `POST /api/auth/login` - Login (sets httpOnly JWT cookie)
- `POST /api/auth/logout` - Logout

### Users
- `GET /api/users/{id}` - Get user profile
- `POST /api/users/{id}/follow?followerId=X` - Follow user
- `POST /api/users/{id}/unfollow?followerId=X` - Unfollow user

### Posts
- `POST /api/posts` - Create post (multipart: post JSON + image file)
- `GET /api/posts/user/{userId}?lastPostId=X&limit=20` - Get user posts

### Feed
- `GET /api/feed?userId=X&lastFeedItemId=Y&limit=20` - Get user feed (cursor-based)

### Notifications
- `GET /api/notifications?userId=X&lastNotificationId=Y&limit=20` - Get notifications

## Features

- JWT authentication with httpOnly cookies
- Fan-out on write for feed generation
- Event-driven architecture with Kafka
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
