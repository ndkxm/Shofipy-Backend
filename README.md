<div align="center">

# 🎮 Shofipy — Game Store Backend

**A production-ready RESTful API backend for a digital game store, built with Spring Boot 3**

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-316192?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-DC382D?style=flat-square&logo=redis&logoColor=white)](https://redis.io/)
[![Stripe](https://img.shields.io/badge/Stripe-008CDD?style=flat-square&logo=stripe&logoColor=white)](https://stripe.com/)
[![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white)](https://www.docker.com/)

</div>

---

## 📋 Table of Contents

- [Overview](#-overview)
- [Architecture](#-architecture)
- [Features](#-features)
- [Tech Stack](#-tech-stack)
- [Project Structure](#-project-structure)
- [Data Model](#-data-model)
- [API Reference](#-api-reference)
- [Security](#-security)
- [Rate Limiting](#-rate-limiting)
- [Payment Flow](#-payment-flow)
- [Configuration](#-configuration)
- [Getting Started](#-getting-started)
- [Docker Deployment](#-docker-deployment)

---

## 🔍 Overview

**Shofipy Backend** is a full-featured e-commerce API for a digital game store. It handles everything from user registration and product catalog management to Stripe-powered payments, game key delivery, and refund processing — all secured with stateless JWT authentication and Redis-backed distributed rate limiting.

---

## 🏛 Architecture

The application follows a classic **layered architecture** pattern:

```
┌────────────────────────────────────────────┐
│              REST Controllers               │  ← HTTP request handling, routing
├────────────────────────────────────────────┤
│              Service Layer                  │  ← Business logic, transactions
├────────────────────────────────────────────┤
│             Repository Layer               │  ← Spring Data JPA, JPQL queries
├────────────────────────────────────────────┤
│            Database (PostgreSQL)           │  ← Persistent storage
└────────────────────────────────────────────┘
         │                     │
    Redis Cache          Cloudinary / Stripe
  (Rate Limiting)        (External Services)
```

**Cross-cutting concerns** handled by filters/config:
- `AuthTokenFilter` — JWT extraction and principal injection
- `RateLimitFilter` — Per-IP / per-user rate limiting via Bucket4j + Redis
- `WebSecurityConfig` — Route-level access control

---

## ✨ Features

### 🔐 Authentication & Authorization
- JWT-based stateless authentication (access token + HTTP-only refresh token cookie)
- Dual-secret tokens: separate signing keys for access and refresh tokens
- Refresh token rotation with database-backed revocation
- Three roles: `ROLE_USER`, `ROLE_STAFF`, `ROLE_ADMIN`
- Password reset via time-limited email token (10-minute expiry)

### 🛍️ Product Catalog
- Full CRUD for products with rich metadata (release date, platform flags: Windows / Mac / Linux)
- Multi-image support: thumbnail + ordered gallery images (via Cloudinary)
- Many-to-many relations: **categories**, **genres**, **developers**; many-to-one: **publisher**
- Advanced product listing: pagination, sorting, full-text keyword search, category/genre filter
- Top products ranking for analytics

### 🛒 Shopping Cart
- Per-user persistent cart (one-to-one with `User`)
- Guest cart merge on login
- Each item tracked with quantity, price snapshot, and discount at time of add

### 📦 Order Management & Payments
- **Two checkout paths:**
  1. **Direct payment** — `placeOrder()` immediately marks order as `PAID`
  2. **Stripe Checkout** — creates a `PENDING_PAYMENT` order → Stripe PaymentIntent → webhook confirmation → `PAID`
- **Inventory reservation**: stock is reserved when a Stripe session starts, released if payment fails or expires
- **Race-condition protection**: `SELECT FOR UPDATE` used when confirming payment from Stripe webhooks to prevent double-processing
- Configurable pending-order expiry (default: 15 minutes), cleaned up by a scheduled task (default: every 60 seconds)
- Full order lifecycle: `PENDING_PAYMENT → PAID → PROCESSING → SHIPPED → DELIVERED`; cancellable paths: `CANCELLED`, `EXPIRED`, `PAYMENT_FAILED`

### 🔑 Game Key System
- Each product has a pool of unique game keys (`AVAILABLE` / `SOLD`)
- On payment confirmation, an available key is automatically assigned to each order item
- Keys are **hidden by default** — users must explicitly "reveal" a key (one-way, irreversible action)
- Once revealed, a key cannot be refunded

### 💸 Refund System
- Users can request a refund for un-revealed game keys
- Admin reviews requests: `PENDING → COMPLETED` (triggers Stripe refund) or `REJECTED`
- Refund approval restores product stock and resets the game key status to `AVAILABLE`

### 📊 Admin Analytics
- Dashboard: total products, total orders, total revenue, daily new users, daily orders, daily revenue, pending orders, low-stock products (< 10)
- Revenue chart API with grouping by **day / week / month** over a configurable date range

### 📧 Email Notifications
- Styled HTML password-reset emails sent via Gmail SMTP
- Branded email template with Shofipy branding and CTA button

### 🗂️ Bulk Game Key Import
- Excel file upload and parsing via Apache POI and fastexcel-reader for bulk game key ingestion

---

## 🛠 Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.4.5 |
| Security | Spring Security 6, JWT (jjwt 0.11.5) |
| Database | PostgreSQL (via Supabase), Spring Data JPA / Hibernate |
| Connection Pool | HikariCP |
| Cache / Rate Limiting | Redis (Upstash), Bucket4j 8.19 + Lettuce |
| Payments | Stripe Java SDK 32.2 |
| Image Storage | Cloudinary |
| Email | Spring Mail (Gmail SMTP) |
| Excel Processing | Apache POI 5.2.5, fastexcel-reader |
| API Docs | SpringDoc OpenAPI 2.8.6 (Swagger UI) |
| Object Mapping | ModelMapper 3.2.4 |
| Build | Maven (mvnw wrapper) |
| Containerization | Docker (multi-stage, Eclipse Temurin 21 Alpine) |

---

## 📁 Project Structure

```
src/main/java/com/ecommerce/project/
│
├── SbEcomApplication.java          # Application entry point
│
├── config/
│   └── AppConstant.java            # Pagination defaults, sort constants
│
├── controller/                     # REST controllers (HTTP layer)
│   ├── AuthController.java         # /api/auth/**
│   ├── UserController.java         # /api/user/**, /api/admin/users
│   ├── ProductController.java      # /api/public/products, /api/admin/...
│   ├── CategoryController.java
│   ├── GenreController.java
│   ├── DeveloperController.java
│   ├── PublisherController.java
│   ├── CartController.java         # /api/cart/**, /api/carts/**
│   ├── OrderController.java        # /api/order/**, /api/admin/orders
│   ├── OrderItemController.java    # Reveal key, refund workflow
│   ├── GameImageController.java
│   ├── AnalyticsController.java    # /api/admin/analytics/**
│   └── PasswordResetController.java
│
├── service/                        # Service interfaces
│   ├── impl/                       # Service implementations
│   │   ├── OrderServiceImp.java    # Core order logic & Stripe integration
│   │   ├── OrderItemServiceImp.java# Key reveal, refund processing
│   │   ├── StripeServiceImp.java   # PaymentIntent & webhook handling
│   │   ├── RateLimitServiceImp.java# Bucket4j + Redis rate limit buckets
│   │   ├── PasswordResetServiceImp.java
│   │   ├── UserServiceImp.java
│   │   ├── ProductServiceImp.java
│   │   └── ...
│   ├── PendingOrderCleanupService.java  # Scheduled expired-order cleanup
│   └── TokenCleanup.java               # Scheduled refresh token cleanup
│
├── entity/                         # JPA entities
│   ├── User.java
│   ├── Role.java / AppRole.java
│   ├── Product.java
│   ├── Category.java / Genre.java / Developer.java / Publisher.java
│   ├── Cart.java / CartItem.java
│   ├── Order.java / OrderItem.java / OrderStatus.java
│   ├── Payment.java
│   ├── GameKey.java / GameKeyStatus.java / GameImage.java
│   ├── Refund.java / RefundStatus.java
│   ├── RefreshToken.java / ResetToken.java
│   └── Address.java
│
├── repository/                     # Spring Data JPA repositories
│
├── dto/                            # Request/Response DTOs
│
├── exception/                      # Global error handling
│   ├── GlobalExceptionHandler.java
│   ├── APIException.java
│   ├── ResourceNotFoundException.java
│   └── InvalidRefreshTokenException.java
│
├── security/
│   ├── WebSecurityConfig.java      # Filter chain, route access rules
│   ├── jwt/
│   │   ├── JwtUtils.java           # Token generation & validation
│   │   ├── AuthTokenFilter.java    # JWT extraction per-request
│   │   └── AuthEntryPointJwt.java  # 401 response handler
│   ├── rate_limit/
│   │   └── RateLimitFilter.java    # Per-endpoint rate limit routing
│   └── service/
│       ├── UserDetailsImp.java
│       └── UserDetailsServiceImp.java
│
└── util/
    ├── AuthUtils.java              # Helpers: loggedInUser(), loggedInUserId()
    ├── ExcelUtils.java             # Excel parsing for game key bulk import
    └── OrderUtils.java
```

---

## 🗃 Data Model

```
User ──── Role
 │
 ├── Cart ──── CartItem ──── Product ──── Category (M:M)
 │                                    ├── Genre    (M:M)
 │                                    ├── Developer(M:M)
 │                                    ├── Publisher(M:1)
 │                                    ├── GameImage(1:M)
 │                                    └── GameKey  (1:M)
 │
 └── Order ──── Payment
          └── OrderItem ──── GameKey (1:1 after payment)
                        └── Refund
```

**Key design decisions:**
- `Product.reservedQuantity` tracks stock locked by `PENDING_PAYMENT` orders, preventing overselling while payment is in progress
- `GameKey.status` transitions: `AVAILABLE → SOLD` (on payment) or `SOLD → AVAILABLE` (on refund)
- `OrderItem.isRevealed` is a one-way flag; revealed keys are permanently ineligible for refund

---

## 📡 API Reference

Interactive API documentation is available at `http://localhost:9090/swagger-ui/index.html` when the application is running.

### Authentication — `/api/auth`

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `POST` | `/api/auth/register` | Public | Register a new user |
| `POST` | `/api/auth/login` | Public | Login; returns access token + sets refresh cookie |
| `POST` | `/api/auth/refresh` | Cookie | Exchange refresh cookie for a new access token |
| `POST` | `/api/auth/signout` | Bearer | Revoke refresh token and clear cookie |
| `GET`  | `/api/auth/user` | Bearer | Get current authenticated user info |
| `POST` | `/api/auth/reset-password` | Public | Request password reset email |
| `GET`  | `/api/auth/reset-password?token=` | Public | Validate reset token |
| `POST` | `/api/auth/reset-password/confirm` | Public | Submit new password |

### Products — `/api/public/products` & `/api/admin`

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `GET`  | `/api/public/products` | Public | List products (paginated, filterable by category/genre/keyword) |
| `GET`  | `/api/public/products/{id}` | Public | Get product by ID |
| `GET`  | `/api/public/categories/{categoryId}/products` | Public | Products by category |
| `POST` | `/api/admin/add/product` | Admin | Create product (JSON) |
| `POST` | `/api/admin/add/product/media` | Admin | Create product with thumbnail + images (multipart) |
| `PUT`  | `/api/admin/products/{id}` | Admin | Update product |
| `DELETE` | `/api/admin/products/{id}` | Admin | Delete product |
| `PUT`  | `/api/admin/products/{id}/image` | Admin | Update product thumbnail |

### Cart — `/api/cart`

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `POST` | `/api/cart/products/{productId}` | Bearer | Add item to cart |
| `GET`  | `/api/carts/users/cart` | Bearer | Get current user's cart |
| `POST` | `/api/carts/merge` | Bearer | Merge guest cart on login |
| `DELETE` | `/api/carts/{cartId}/products/{productId}` | Bearer | Remove item from cart |

### Orders & Payments — `/api/order`

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `POST` | `/api/order/users/payments/{paymentMethod}` | Bearer | Place order (direct payment) |
| `POST` | `/api/order/stripe-client-secret` | Bearer | Create Stripe PaymentIntent; returns `clientSecret` |
| `GET`  | `/api/order/users/{orderId}` | Bearer | Get single user order |
| `GET`  | `/api/order/users` | Bearer | Get all orders for current user |
| `POST` | `/api/stripe/webhook` | Public | Stripe webhook receiver |
| `GET`  | `/api/admin/orders` | Admin | List all orders (paginated, searchable) |
| `PATCH` | `/api/admin/orders/{orderId}/status` | Admin | Update order status |
| `GET`  | `/api/admin/user/history` | Admin | Get order history for any user |

### Order Items — Game Keys & Refunds

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `PATCH` | `/api/users/{userId}/order/{orderItemId}/reveal-key` | Bearer | Reveal the game key (one-time, irreversible) |
| `PATCH` | `/api/users/{userId}/order/{orderItemId}/request-refund` | Bearer | Submit refund request |
| `PATCH` | `/api/users/{userId}/order/{orderItemId}/accept-refund` | Admin | Approve refund + trigger Stripe refund |
| `PATCH` | `/api/admin/orders/items/{orderItemId}/reject-refund` | Admin | Reject refund request |
| `GET`  | `/api/admin/refunds` | Admin | List all refund requests |

### Analytics — `/api/admin/analytics`

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `GET`  | `/api/admin/analytics/dashboard` | Admin | Dashboard KPI summary |
| `GET`  | `/api/admin/analytics/revenue/chart?from=&to=&groupBy=` | Admin | Revenue chart (DAY / WEEK / MONTH) |
| `GET`  | `/api/admin/analytics/top-product?limit=10` | Admin | Top-selling products |

### Users — `/api/user` & `/api/admin/users`

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `PATCH` | `/api/user/{userId}/update` | Bearer | Update user profile |
| `PATCH` | `/api/user/{userId}/password` | Bearer | Change password |
| `PUT`  | `/api/user/{userId}/avatar` | Bearer | Update avatar image |
| `GET`  | `/api/admin/users` | Admin | List all users (paginated) |
| `POST` | `/api/admin/users` | Admin | Create user with specified role |
| `PUT`  | `/api/admin/users/{userId}/role` | Admin | Change user role |

---

## 🔐 Security

### JWT Token Strategy

The application uses **two separate JWT tokens** with independent signing keys:

| Token | Storage | Lifetime | Purpose |
|-------|---------|----------|---------|
| **Access Token** | `Authorization: Bearer <token>` header | 15 minutes | Authenticate API requests |
| **Refresh Token** | HTTP-only, `SameSite` cookie | 7 days | Renew access tokens silently |

Token claims include a `type` field (`"access"` / `"refresh"`) to prevent token substitution attacks.

### Route Access Matrix

| Route Pattern | Access |
|---------------|--------|
| `/api/auth/**` | Public |
| `/api/public/**` | Public |
| `/api/stripe/webhook` | Public |
| `/swagger-ui/**`, `/v3/api-docs/**` | Public |
| `/api/admin/**` | `ROLE_ADMIN` only |
| All other `/api/**` | Authenticated users |

### Password Security

All passwords are hashed using **BCrypt** before storage. Password changes and resets always re-hash via `PasswordEncoder`.

---

## ⚡ Rate Limiting

Rate limiting is implemented as a **Servlet filter** (`RateLimitFilter`) using **Bucket4j** with a **Redis-backed distributed token bucket** (via Upstash), making it safe for multi-instance deployments.

| Endpoint Category | Limit | Window | Key By |
|---|---|---|---|
| Auth (`/api/auth/**`) | 5 requests | 15 minutes | IP address |
| Payment (Stripe checkout) | 5 requests | 1 hour | User ID |
| Public reads (`GET /api/public/**`) | 60 requests | 1 minute | IP address |
| User actions (cart, refund, reveal-key) | 20 requests | 1 minute | User ID |

Exceeding a limit returns **HTTP 429** with a `Retry-After: 60` header.

---

## 💳 Payment Flow

```
Frontend                     Backend                        Stripe
   │                            │                              │
   │── POST /order/stripe-client-secret ──▶│                   │
   │                            │── createPendingStripeOrder() │
   │                            │   ├─ reserve stock           │
   │                            │   ├─ create Order (PENDING)  │
   │                            │── PaymentIntent.create() ──▶ │
   │                            │◀─────────── clientSecret ─── │
   │◀── { orderId, clientSecret } ──────────│                  │
   │                            │                              │
   │── confirmPayment(clientSecret) ──────────────────────────▶│
   │                            │                              │
   │                            │◀── Webhook: payment_intent.succeeded
   │                            │── markOrderPaidFromStripe()  │
   │                            │   ├─ SELECT FOR UPDATE (race protection)
   │                            │   ├─ validate amount & currency
   │                            │   ├─ convertReservationToSale()
   │                            │   ├─ assignKeyToOrderItem()  │
   │                            │   └─ Order status → PAID     │
```

**Expiry**: If the user abandons the payment, a scheduled task (`PendingOrderCleanupService`) runs every 60 seconds and expires orders whose `expiresAt` has passed, releasing reserved stock.

---

## ⚙️ Configuration

All sensitive configuration is injected via environment variables. Create a `.env` file at the project root (already gitignored):

```env
# Database (PostgreSQL / Supabase)
SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/postgres?sslmode=require
SPRING_DATASOURCE_USERNAME=your_username
SPRING_DATASOURCE_PASSWORD=your_password

# JWT
JWTSECRET=<base64-encoded-secret-at-least-256-bits>

# Redis (Upstash or self-hosted)
REDIS_URL=rediss://default:<password>@<host>:<port>

# Stripe
STRIPE_SECRET_KEY=sk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...

# Cloudinary
CLOUDINARY_CLOUDNAME=your_cloud_name
CLOUDINARY_APIKEY=your_api_key
CLOUDINARY_APISECRET=your_api_secret

# Email (Gmail SMTP)
MAIL_USERNAME=your@gmail.com
MAIL_PASSWORD=your_app_password

# Optional tuning
CHECKOUT_PENDING_ORDER_EXPIRY_MINUTES=15
CHECKOUT_PENDING_ORDER_CLEANUP_MS=60000
```

### Key `application.properties` Settings

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `9090` | HTTP port |
| `spring.jpa.hibernate.ddl-auto` | `update` | Schema management strategy |
| `spring.jwt.access.expiration` | `900000` (15 min) | Access token TTL in ms |
| `spring.jwt.refresh.expiration` | `604800000` (7 days) | Refresh token TTL in ms |
| `spring.datasource.hikari.maximum-pool-size` | `5` | HikariCP max connections |
| `checkout.pending-order-expiry-minutes` | `15` | Stripe session window |
| `checkout.pending-order-cleanup-ms` | `60000` | Cleanup scheduler interval |

---

## 🚀 Getting Started

### Prerequisites

- Java 21+
- Maven (or use the included `mvnw` wrapper)
- A running PostgreSQL instance
- A Redis instance (local or Upstash)
- Stripe account (for payment features)
- Cloudinary account (for image uploads)

### Local Development

1. **Clone the repository**
   ```bash
   git clone <repo-url>
   cd SpringBoot-Ecommerce-Backend
   ```

2. **Configure environment**
   ```bash
   cp .env.example .env
   # Edit .env with your credentials
   ```

3. **Run with Maven wrapper**
   ```bash
   ./mvnw spring-boot:run
   ```
   On Windows:
   ```cmd
   mvnw.cmd spring-boot:run
   ```

4. **Access Swagger UI**
   ```
   http://localhost:9090/swagger-ui/index.html
   ```

5. **Seed initial roles** — The application seeds `ROLE_USER`, `ROLE_ADMIN`, and `ROLE_STAFF` on first startup via a `CommandLineRunner` in `WebSecurityConfig`. Ensure your database is reachable before the first boot.

---

## 🐳 Docker Deployment

The project ships with a **multi-stage Dockerfile** that produces a lean production image:

```dockerfile
# Stage 1: Build — compiles and packages the JAR
FROM eclipse-temurin:21-jdk-alpine AS build

# Stage 2: Run — copies only the JAR, exposes port 8080
FROM eclipse-temurin:21-jre-alpine
```

### Build & Run

```bash
# Build image
docker build -t shofipy-backend .

# Run with environment variables
docker run -p 9090:8080 \
  -e SPRING_DATASOURCE_URL="..." \
  -e SPRING_DATASOURCE_USERNAME="..." \
  -e SPRING_DATASOURCE_PASSWORD="..." \
  -e JWTSECRET="..." \
  -e REDIS_URL="..." \
  -e STRIPE_SECRET_KEY="..." \
  -e STRIPE_WEBHOOK_SECRET="..." \
  -e CLOUDINARY_CLOUDNAME="..." \
  -e CLOUDINARY_APIKEY="..." \
  -e CLOUDINARY_APISECRET="..." \
  -e MAIL_USERNAME="..." \
  -e MAIL_PASSWORD="..." \
  shofipy-backend
```

> **Note:** The Docker container exposes port `8080`. Map it to your desired host port with `-p <host>:8080`.

---

## 📄 License

This project is developed for educational purposes. All rights reserved © 2026 Shofipy.
