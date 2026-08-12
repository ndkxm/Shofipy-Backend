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
- [Docker Compose](#-docker-compose)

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
- `AuthTokenFilter` — JWT extraction and principal injection per request
- `RateLimitFilter` — Per-IP / per-user rate limiting via Bucket4j + Redis
- `WebSecurityConfig` — Route-level access control (STATELESS session, BCrypt)

---

## ✨ Features

### 🔐 Authentication & Authorization
- JWT-based stateless authentication (access token + HTTP-only refresh token cookie)
- Dual-secret tokens: separate signing keys for access and refresh tokens
- Refresh token rotation with database-backed revocation
- Three roles: `ROLE_USER`, `ROLE_STAFF`, `ROLE_ADMIN`
- Password reset via time-limited email token (10-minute expiry, styled HTML email)

### 🛍️ Product Catalog
- Full CRUD for products with rich metadata (release date, platform flags: Windows / Mac / Linux)
- Multi-image support: thumbnail + ordered gallery images (via Cloudinary)
- Many-to-many relations: **categories**, **genres**, **developers**; many-to-one: **publisher**
- Image management per resource: categories, genres, developers, and publishers all support logo/image upload
- Advanced product listing: pagination, sorting, keyword search, category/genre filter
- Top products ranking for analytics dashboard

### 🛒 Shopping Cart
- Per-user persistent cart (one-to-one with `User`)
- Guest cart merge on login
- Each item is always quantity 1 (digital keys are unique per purchase)

### 📦 Order Management & Payments
- **Two checkout paths:**
  1. **Direct payment** — `placeOrder()` immediately marks order as `PAID`
  2. **Stripe Checkout** — creates `PENDING_PAYMENT` order → Stripe PaymentIntent → webhook confirmation → `PAID`
- **Inventory reservation**: stock is locked when a Stripe session starts, released if payment fails or expires
- **Race-condition protection**: `SELECT FOR UPDATE` on webhook processing to prevent double-charging
- Configurable pending-order expiry (default: 15 min), cleaned by a scheduled task every 60 s
- Full order lifecycle: `PENDING_PAYMENT → PAID → PROCESSING → SHIPPED → DELIVERED`; terminal states: `CANCELLED`, `EXPIRED`, `PAYMENT_FAILED`

### 🔑 Game Key System
- Each product holds a pool of unique game keys (`AVAILABLE` / `SOLD`)
- On payment confirmation, an available key is auto-assigned to each order item
- Keys are **hidden by default** — user must explicitly "reveal" (one-way, irreversible action)
- Once revealed, the key is ineligible for refund

### 💸 Refund System
- Users may request refunds for **un-revealed** keys only
- Admin workflow: `PENDING → COMPLETED` (triggers Stripe refund + restores stock + resets key to `AVAILABLE`) or `REJECTED`

### 📊 Admin Analytics
- Dashboard KPIs: total products, total orders, total revenue, new users today, new orders today, revenue today, pending orders, low-stock products (< 10)
- Revenue chart API grouped by **day / week / month** over a custom date range

### 👤 User Management (Admin)
- Paginated user listing with keyword search
- Admin-created users with role assignment
- Role update for existing users
- Single user delete and **bulk delete** by list of IDs
- Per-user total spending lookup

### 📧 Email Notifications
- Styled branded HTML emails for password reset (Shofipy branding, CTA button, expiry notice)
- Sent via Gmail SMTP with TLS

### 🗂️ Bulk Game Key Import
- Excel file upload and parsing via Apache POI + fastexcel-reader for bulk key ingestion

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
| Excel Processing | Apache POI 5.2.5, fastexcel-reader 0.15.3 |
| API Docs | SpringDoc OpenAPI 2.8.6 (Swagger UI) |
| Object Mapping | ModelMapper 3.2.4 |
| Build | Maven (mvnw wrapper) |
| Containerization | Docker (multi-stage, Eclipse Temurin 21 Alpine) |

---

## 📁 Project Structure

```
src/main/java/com/ecommerce/project/
│
├── SbEcomApplication.java               # Application entry point
│
├── config/
│   └── AppConstant.java                 # Pagination defaults, sort field constants
│
├── controller/                          # REST controllers (HTTP layer)
│   ├── AuthController.java              # /api/auth/**
│   ├── PasswordResetController.java     # /api/auth/reset-password/**
│   ├── UserController.java              # /api/user/**, /api/admin/users/**
│   ├── ProductController.java           # /api/public/products/**, /api/admin/products/**
│   ├── CategoryController.java          # /api/public/categories/**, /api/admin/category/**
│   ├── GenreController.java             # /api/public/genres/**, /api/admin/genre/**
│   ├── DeveloperController.java         # /api/public/developers/**, /api/admin/developer/**
│   ├── PublisherController.java         # /api/public/publishers/**, /api/admin/publisher/**
│   ├── GameImageController.java         # /api/public/products/{id}/images, /api/admin/products/{id}/images/**
│   ├── CartController.java              # /api/cart/**, /api/carts/**
│   ├── OrderController.java             # /api/order/**, /api/admin/orders/**
│   ├── OrderItemController.java         # Reveal key, refund lifecycle
│   └── AnalyticsController.java         # /api/admin/analytics/**
│
├── service/                             # Service interfaces
│   ├── impl/                            # Service implementations
│   │   ├── OrderServiceImp.java         # Core order logic & Stripe integration
│   │   ├── OrderItemServiceImp.java     # Key reveal, refund processing
│   │   ├── StripeServiceImp.java        # PaymentIntent & webhook handling
│   │   ├── RateLimitServiceImp.java     # Bucket4j + Redis rate limit buckets
│   │   ├── PasswordResetServiceImp.java # Token generation & email dispatch
│   │   ├── UserServiceImp.java
│   │   ├── ProductServiceImp.java
│   │   └── ...
│   ├── PendingOrderCleanupService.java  # @Scheduled expired-order cleanup
│   └── TokenCleanup.java               # @Scheduled refresh token cleanup
│
├── entity/                              # JPA entities
│   ├── User.java / Role.java / AppRole.java
│   ├── Product.java
│   ├── Category.java / Genre.java / Developer.java / Publisher.java
│   ├── GameImage.java / GameKey.java / GameKeyStatus.java
│   ├── Cart.java / CartItem.java
│   ├── Order.java / OrderItem.java / OrderStatus.java
│   ├── Payment.java
│   ├── Refund.java / RefundStatus.java
│   └── RefreshToken.java / ResetToken.java
│
├── repository/                          # Spring Data JPA repositories
│
├── dto/                                 # Request/Response DTOs
│
├── exception/                           # Global error handling
│   ├── GlobalExceptionHandler.java
│   ├── APIException.java
│   ├── ResourceNotFoundException.java
│   └── InvalidRefreshTokenException.java
│
├── security/
│   ├── WebSecurityConfig.java           # Filter chain, route access rules, role seeding
│   ├── jwt/
│   │   ├── JwtUtils.java                # Token generation & validation
│   │   ├── AuthTokenFilter.java         # JWT extraction per-request
│   │   └── AuthEntryPointJwt.java       # 401 response handler
│   ├── rate_limit/
│   │   └── RateLimitFilter.java         # Per-endpoint rate limit routing
│   └── service/
│       ├── UserDetailsImp.java
│       └── UserDetailsServiceImp.java
│
└── util/
    ├── AuthUtils.java                   # loggedInUser(), loggedInUserId(), loggedInUserEmail()
    ├── ExcelUtils.java                  # Excel parsing for bulk game key import
    └── OrderUtils.java
```

---

## 🗃 Data Model

```
User ──── Role (ROLE_USER | ROLE_STAFF | ROLE_ADMIN)
 │
 ├── Cart ──── CartItem ──── Product ──── Category  (M:M)
 │                                    ├── Genre     (M:M)
 │                                    ├── Developer (M:M)
 │                                    ├── Publisher (M:1)
 │                                    ├── GameImage (1:M, ordered)
 │                                    └── GameKey   (1:M, pool)
 │
 └── Order ──── Payment
          └── OrderItem ──── GameKey (1:1, assigned on payment)
                        └── Refund  (optional)
```

**Key design decisions:**
- `Product.reservedQuantity` — stock held by `PENDING_PAYMENT` orders to prevent overselling during payment window
- `GameKey.status` — `AVAILABLE → SOLD` on payment; `SOLD → AVAILABLE` on approved refund
- `OrderItem.isRevealed` — one-way flag; once `true` the key is shown and refund is permanently blocked

---

## 📡 API Reference

Interactive Swagger UI: `http://localhost:9090/swagger-ui/index.html`

### 🔐 Authentication — `/api/auth`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `POST` | `/api/auth/register` | Public | Register a new user |
| `POST` | `/api/auth/login` | Public | Login — returns access token + sets refresh cookie |
| `POST` | `/api/auth/refresh` | Cookie | Exchange refresh cookie for a new access token |
| `POST` | `/api/auth/signout` | Bearer | Revoke refresh token and clear cookie |
| `GET`  | `/api/auth/user` | Bearer | Get current authenticated user info |
| `GET`  | `/api/auth/username` | Bearer | Get current authenticated username |
| `POST` | `/api/auth/reset-password` | Public | Request password reset email |
| `GET`  | `/api/auth/reset-password?token=` | Public | Validate reset token |
| `POST` | `/api/auth/reset-password/confirm` | Public | Set new password using valid token |

### 🛍️ Products — `/api/public/products` & `/api/admin`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET`  | `/api/public/products` | Public | List products (paginated; filter by `category`, `genre`, `keyword`) |
| `GET`  | `/api/public/products/{productId}` | Public | Get product by ID |
| `GET`  | `/api/public/categories/{categoryId}/products` | Public | Products by category (paginated) |
| `GET`  | `/api/public/products/keyword/{keyword}` | Public | Products by keyword (paginated) |
| `POST` | `/api/admin/add/product` | Admin | Create product (JSON only) |
| `POST` | `/api/admin/add/product/media` | Admin | Create product with thumbnail + gallery images (multipart) |
| `PUT`  | `/api/admin/products/{productId}` | Admin | Update product metadata |
| `DELETE` | `/api/admin/products/{productId}` | Admin | Delete product |
| `PUT`  | `/api/admin/products/{productId}/image` | Admin | Replace product thumbnail (multipart) |

### 🖼️ Product Gallery Images — `/api/products/{productId}/images`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET`  | `/api/public/products/{productId}/images` | Public | Get all description images of a product |
| `POST` | `/api/admin/products/{productId}/images` | Admin | Upload and add a description image (multipart) |
| `DELETE` | `/api/admin/products/{productId}/images/{imageId}` | Admin | Delete a specific description image |
| `PATCH` | `/api/admin/products/{productId}/images/reorder` | Admin | Reorder description images (body: ordered list of image IDs) |

### 🏷️ Categories, Genres, Developers, Publishers

Each of these four resources follows the same pattern:

| Method | Endpoint Pattern | Access | Description |
|--------|-----------------|--------|-------------|
| `GET`  | `/api/public/{resources}` | Public | List all (paginated) |
| `POST` | `/api/admin/{resource}` | Admin | Create |
| `PUT`  | `/api/admin/{resource}/{id}` | Admin | Update |
| `DELETE` | `/api/admin/{resource}/{id}` | Admin | Delete |
| `PUT`  | `/api/admin/{resource}/{id}/image` | Admin | Upload logo/image (multipart) |

*Resources: `categories` / `category`, `genres` / `genre`, `developers` / `developer`, `publishers` / `publisher`*

### 🛒 Cart — `/api/cart` & `/api/carts`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `POST` | `/api/cart/products/{productId}` | Bearer | Add product to cart |
| `GET`  | `/api/carts/users/cart` | Bearer | Get current user's cart |
| `POST` | `/api/carts/merge` | Bearer | Merge guest cart items on login |
| `DELETE` | `/api/carts/{cartId}/products/{productId}` | Bearer | Remove item from cart |
| `GET`  | `/api/carts` | Bearer | Get all carts (admin use) |

### 📦 Orders & Payments — `/api/order`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `POST` | `/api/order/users/payments/{paymentMethod}` | Bearer | Place order (direct payment, immediate `PAID`) |
| `POST` | `/api/order/stripe-client-secret` | Bearer | Create Stripe PaymentIntent; returns `orderId` + `clientSecret` |
| `GET`  | `/api/order/users/{orderId}` | Bearer | Get a specific order for the current user |
| `GET`  | `/api/order/users` | Bearer | Get all orders for the current user |
| `POST` | `/api/stripe/webhook` | Public | Stripe webhook receiver (signature-verified) |
| `GET`  | `/api/admin/orders` | Admin | List all orders (paginated, keyword search) |
| `PATCH` | `/api/admin/orders/{orderId}/status` | Admin | Update order status |
| `GET`  | `/api/admin/user/history` | Admin | Get order history for any user by `userId` |

### 🔑 Order Items — Game Keys & Refunds

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `PATCH` | `/api/users/{userId}/order/{orderItemId}/reveal-key` | Bearer | Reveal game key (one-time, irreversible) |
| `PATCH` | `/api/users/{userId}/order/{orderItemId}/request-refund` | Bearer | Submit a refund request |
| `PATCH` | `/api/users/{userId}/order/{orderItemId}/accept-refund` | Admin | Approve refund → Stripe refund triggered |
| `PATCH` | `/api/admin/orders/items/{orderItemId}/reject-refund` | Admin | Reject a refund request |
| `GET`  | `/api/admin/refunds` | Admin | List all refund requests |

### 📊 Analytics — `/api/admin/analytics`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET`  | `/api/admin/analytics/dashboard` | Admin | Dashboard KPI summary |
| `GET`  | `/api/admin/analytics/revenue/chart?from=&to=&groupBy=` | Admin | Revenue chart (DAY / WEEK / MONTH) |
| `GET`  | `/api/admin/analytics/top-product?limit=10` | Admin | Top-selling products |

### 👤 Users — `/api/user` & `/api/admin/users`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `PATCH` | `/api/user/{userId}/update` | Bearer | Update own profile info |
| `PATCH` | `/api/user/{userId}/password` | Bearer | Change own password |
| `PUT`  | `/api/user/{userId}/avatar` | Bearer | Update own avatar image |
| `GET`  | `/api/user/{userId}/total-spent` | Bearer | Get total amount spent (own account only) |
| `GET`  | `/api/admin/users` | Admin | List all users (paginated, keyword search) |
| `POST` | `/api/admin/users` | Admin | Create a user with a specified role |
| `PUT`  | `/api/admin/users/{userId}/role` | Admin | Update a user's role |
| `DELETE` | `/api/admin/users/{userId}` | Admin | Delete a single user |
| `DELETE` | `/api/admin/users/bulk` | Admin | Bulk delete users by list of IDs |

---

## 🔐 Security

### JWT Token Strategy

The application issues **two separate JWT tokens** with independent HMAC signing keys:

| Token | Transport | Lifetime | Purpose |
|-------|-----------|----------|---------|
| **Access Token** | `Authorization: Bearer <token>` header | 15 minutes | Authenticate API requests |
| **Refresh Token** | HTTP-only, `SameSite` cookie | 7 days | Silently renew access tokens |

Tokens carry a `type` claim (`"access"` / `"refresh"`) to prevent cross-token substitution. The refresh token is also persisted in the database and can be individually revoked on sign-out.

### Route Access Matrix

| Route Pattern | Access Level |
|---------------|-------------|
| `/api/auth/**` | Public |
| `/api/public/**` | Public |
| `/api/stripe/webhook` | Public |
| `/swagger-ui/**`, `/v3/api-docs/**` | Public |
| `/api/admin/**` | `ROLE_ADMIN` only |
| All other `/api/**` | Any authenticated user |

### Password Security

Passwords are hashed with **BCrypt** before storage. All change/reset flows re-hash through the same `PasswordEncoder` bean.

---

## ⚡ Rate Limiting

Implemented as a **Servlet filter** (`RateLimitFilter`) using **Bucket4j** backed by **Redis** (Upstash), safe for horizontal scaling.

| Endpoint Category | Bucket Key | Capacity | Refill Window |
|---|---|---|---|
| Auth (`/api/auth/**`) | IP address | 10 | 5 minutes |
| Payment (Stripe checkout / place order) | User ID | 10 | 1 hour |
| Public reads (`GET /api/public/**`) | IP address | 60 | 1 minute |
| User actions (cart, refund, reveal-key) | User ID | 20 | 1 minute |

Exceeding a limit returns **HTTP 429** with `Retry-After: 60`.

---

## 💳 Payment Flow

```
Frontend                      Backend                         Stripe
   │                             │                               │
   │── POST /order/stripe-client-secret ──▶│                     │
   │                             │── createPendingStripeOrder()  │
   │                             │   ├─ validate cart snapshot   │
   │                             │   ├─ reserve stock            │
   │                             │   └─ create Order (PENDING)   │
   │                             │── PaymentIntent.create() ───▶ │
   │                             │◀─────────── clientSecret ──── │
   │◀── { orderId, clientSecret } ──────────│                    │
   │                             │                               │
   │── confirmPayment(clientSecret) ───────────────────────────▶ │
   │                             │                               │
   │                             │◀── payment_intent.succeeded ──│
   │                             │── markOrderPaidFromStripe()   │
   │                             │   ├─ SELECT FOR UPDATE        │
   │                             │   ├─ validate amount/currency │
   │                             │   ├─ convertReservationToSale │
   │                             │   ├─ assignKeyToOrderItem()   │
   │                             │   └─ Order status → PAID      │
```

**Expiry flow**: `PendingOrderCleanupService` runs every 60 seconds, finds orders with `PENDING_PAYMENT` where `expiresAt < now()`, and releases reserved stock back to the pool.

---

## ⚙️ Configuration

Create a `.env` file at the project root (gitignored by default):

```env
# Database (PostgreSQL / Supabase)
SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/postgres?sslmode=require
SPRING_DATASOURCE_USERNAME=your_username
SPRING_DATASOURCE_PASSWORD=your_password

# JWT (must be a Base64-encoded secret, at least 256 bits)
JWTSECRET=<base64-encoded-secret>

# Redis (Upstash or self-hosted)
REDIS_URL=rediss://default:<password>@<host>:<port>

# Stripe
STRIPE_SECRET_KEY=sk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...

# Cloudinary
CLOUDINARY_CLOUDNAME=your_cloud_name
CLOUDINARY_APIKEY=your_api_key
CLOUDINARY_APISECRET=your_api_secret

# Email (Gmail SMTP App Password)
MAIL_USERNAME=your@gmail.com
MAIL_PASSWORD=your_app_password

# Optional tuning
CHECKOUT_PENDING_ORDER_EXPIRY_MINUTES=15
CHECKOUT_PENDING_ORDER_CLEANUP_MS=60000
```

### Key `application.properties` Settings

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `9090` | HTTP server port |
| `spring.jpa.hibernate.ddl-auto` | `update` | Auto schema update on startup |
| `spring.jwt.access.expiration` | `900000` (15 min) | Access token TTL in ms |
| `spring.jwt.refresh.expiration` | `604800000` (7 days) | Refresh token TTL in ms |
| `spring.datasource.hikari.maximum-pool-size` | `5` | HikariCP max DB connections |
| `checkout.pending-order-expiry-minutes` | `15` | Stripe payment session window |
| `checkout.pending-order-cleanup-ms` | `60000` | Cleanup scheduler interval (ms) |

---

## 🚀 Getting Started

### Prerequisites

- Java 21+
- Maven (or use the included `mvnw` wrapper — no separate install needed)
- PostgreSQL instance (local or cloud, e.g. Supabase)
- Redis instance (local or Upstash)
- Stripe account (for payment features)
- Cloudinary account (for image uploads)

### Local Development

1. **Clone the repository**
   ```bash
   git clone <repo-url>
   cd SpringBoot-Ecommerce-Backend
   ```

2. **Set up environment**

   Copy `.env.example` to `.env` (or create `.env` from scratch) and fill in all values.

3. **Run with Maven wrapper**

   Linux / macOS:
   ```bash
   ./mvnw spring-boot:run
   ```
   Windows:
   ```cmd
   mvnw.cmd spring-boot:run
   ```

4. **Access the API**

   | URL | Purpose |
   |-----|---------|
   | `http://localhost:9090/swagger-ui/index.html` | Interactive API docs |
   | `http://localhost:9090/v3/api-docs` | Raw OpenAPI JSON |

5. **Initial role seeding**

   On first startup, `WebSecurityConfig` seeds `ROLE_USER`, `ROLE_ADMIN`, and `ROLE_STAFF` via a `CommandLineRunner`. Ensure the database is reachable before the first boot.

---

## 🐳 Docker Deployment

The `Dockerfile` uses a **multi-stage build** to produce a lean production image:

```
Stage 1 (build):  eclipse-temurin:21-jdk-alpine
                  → resolves dependencies, compiles, packages JAR

Stage 2 (run):    eclipse-temurin:21-jre-alpine
                  → copies only the JAR, EXPOSE 9090
```

### Build & Run (manual)

```bash
# Build the image
docker build -t shofipy-backend .

# Run — all env vars are loaded from your .env file
docker run -p 9090:9090 --env-file .env shofipy-backend
```

---

## 🐙 Docker Compose

The project ships with a `docker-compose.yml` that orchestrates two services:

| Service | Image | Purpose |
|---------|-------|---------|
| `backend` | Built from `Dockerfile` | The Spring Boot application |
| `stripe-cli` | `stripe/stripe-cli:latest` | Forwards Stripe webhook events to the local backend during development |

```yaml
services:
  backend:
    build: .
    env_file:
      - .env
    ports:
      - "9090:9090"

  stripe-cli:
    image: stripe/stripe-cli:latest
    command: listen --forward-to http://backend:9090/api/webhook
    environment:
      STRIPE_SECRET_KEY: ${STRIPE_SECRET_KEY}
    depends_on:
      - backend
```

### Usage

1. **Make sure your `.env` is filled in** (see [Configuration](#%EF%B8%8F-configuration))

2. **Start both services:**
   ```bash
   docker compose up --build
   ```

3. **Start in detached mode:**
   ```bash
   docker compose up --build -d
   ```

4. **Stop and remove containers:**
   ```bash
   docker compose down
   ```

> **Stripe CLI note:** The `stripe-cli` service listens for real Stripe events and proxies them to `http://backend:9090/api/webhook` inside the Docker network. This is useful during local development so you don't need to expose your machine with `ngrok`. In production, point your Stripe Dashboard webhook URL directly to your server.

---

## 📄 License

This project is developed for educational purposes. All rights reserved © 2026 Shofipy.
