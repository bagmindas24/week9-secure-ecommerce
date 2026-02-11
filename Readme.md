# Secure E-commerce Platform with Multi-Tenant Architecture

A secure, enterprise-grade e-commerce platform with multi-tenant architecture, advanced Spring Security features, JWT authentication with refresh tokens, role-based access control, OAuth2 social login, and comprehensive security auditing. This project demonstrates production-ready security implementation with Spring Boot 3.x.

**Author:** Week 9 Advanced Spring Boot & Security  
**Java Version:** 17  
**Spring Boot Version:** 3.5.10  

## Table of Contents

- [Project Overview](#project-overview)
- [Security Features](#security-features)
- [Architecture](#architecture)
- [Setup Instructions](#setup-instructions)
- [API Endpoints](#api-endpoints)
- [Configuration](#configuration)
- [Security Implementation Details](#security-implementation-details)
- [Testing & Validation](#testing--validation)
- [Security Best Practices](#security-best-practices)
- [Troubleshooting](#troubleshooting)

## Project Overview

### Goals & Objectives

This secure e-commerce platform implements enterprise-level security patterns including:

**JWT-based Authentication** - Stateless, token-driven security  
**Multi-Tenant Architecture** - Database-level tenant isolation  
**Role-Based Access Control (RBAC)** - Admin, Vendor, Customer roles  
**OAuth2 Social Login** - Google and GitHub integration  
**API Rate Limiting** - DDoS protection using Resilience4j  
**Security Auditing** - Comprehensive audit trail with AOP  
**Token Rotation & Blacklisting** - Secure session management  
**Input Validation & Sanitization** - SQL injection prevention  

### Technology Stack

| Component | Technology | Version |
|-----------|-----------|---------|
| **Java Runtime** | OpenJDK | 17 LTS |
| **Framework** | Spring Boot | 3.5.10 |
| **Security** | Spring Security | 6.x |
| **Database** | PostgreSQL | 15 |
| **Cache/Sessions** | Redis | Latest |
| **JWT Library** | JJWT | 0.12.5 |
| **Rate Limiting** | Resilience4j | Latest |
| **ORM** | JPA/Hibernate | Latest |
| **Build Tool** | Maven | 3.x |
| **Containerization** | Docker & Docker Compose | Latest |

---

## Security Features

### Authentication System

#### JWT Token Implementation
- **Access Tokens**: 15-minute expiration for API requests
- **Refresh Tokens**: 7-day expiration for token rotation
- **Token Signing**: HS512 algorithm with 512-bit secret
- **Token Validation**: Signature, expiration, and claim verification

```yaml
# Token Configuration (application.yml)
app:
  security:
    jwt:
      secret: "bXlzdXBlcnNlY3JldGtleW15c3VwZXJzZWNyZXRrZXk="
      access-token-expiration: 900000        # 15 minutes
      refresh-token-expiration: 604800000   # 7 days
```

#### Token Lifecycle

```
1. User Login
   ├─ Credentials validated via BCrypt
   ├─ Access Token generated (15 min)
   ├─ Refresh Token generated & stored in Redis (7 days)
   └─ Tokens returned in response

2. API Requests
   ├─ Bearer token validated via JWT filter
   ├─ Token blacklist checked
   ├─ Claims extracted & role authorities set
   └─ Request processed with authenticated context

3. Token Refresh
   ├─ Refresh token validated
   ├─ Old refresh token deleted (rotation)
   ├─ New access & refresh tokens generated
   └─ Updated tokens returned

4. Logout
   ├─ Access token blacklisted in Redis
   ├─ Blacklist stored until token expiration
   └─ User session terminated
```

#### OAuth2 Social Login
- **Providers**: Google, GitHub
- **Auto-Provisioning**: Automatic user creation on first login
- **Email Verification**: OAuth users auto-verified
- **JWT Integration**: OAuth users receive JWT tokens
- **Account Linking**: Support for linking social accounts

### Authorization System

#### Role-Based Access Control (RBAC)

| Role | Description | Permissions |
|------|-------------|-------------|
| **ROLE_ADMIN** | System administrator | All endpoints, user management, tenant admin |
| **ROLE_VENDOR** | Product vendor | Create/update own products, view sales |
| **ROLE_CUSTOMER** | Regular customer | Browse products, create orders, manage cart |

#### Method-Level Security

```java
// Admin-only operations
@PreAuthorize("hasRole('ADMIN')")
public void deleteProduct(Long id) { }

// Multiple roles
@PreAuthorize("hasAnyRole('ADMIN','VENDOR')")
public Product createProduct(Product p) { }

// Complex expressions
@PreAuthorize("hasAnyRole('ADMIN','VENDOR','CUSTOMER')")
public List<Product> getAll() { }
```

### Multi-Tenancy

#### Architecture
- **Isolation Level**: Database schema per tenant
- **Resolution Method**: Extract tenant ID from JWT token
- **Routing**: ThreadLocal-based tenant context
- **Shared Resources**: Users, roles, audit logs (shared database)
- **Tenant-Specific**: Products, orders, payments (per-tenant schemas)

#### Implementation Flow

```
HTTP Request
    ↓
TenantFilter
    ├─ Extract JWT token
    ├─ Get tenant ID from claims
    ├─ Set TenantContext (ThreadLocal)
    └─ Route to tenant-specific database
    ↓
JwtAuthenticationFilter
    ├─ Validate token
    ├─ Create SecurityContext
    └─ Allow request to proceed
    ↓
Service Layer
    ├─ Read TenantContext
    ├─ Query tenant-specific data
    └─ Return results
    ↓
Clear TenantContext
```

### API Rate Limiting

Implemented with **Resilience4j** to prevent abuse:

```yaml
resilience4j:
  ratelimiter:
    instances:
      loginLimiter:
        limit-for-period: 5           # 5 requests
        limit-refresh-period: 5m      # per 5 minutes
        timeout-duration: 0

      apiLimiter:
        limit-for-period: 100         # 100 requests
        limit-refresh-period: 1m      # per 1 minute
```

**Rate Limit Endpoints**:
- `POST /api/auth/login` - 5 requests per 5 minutes per IP
- `All /api/* endpoints` - 100 requests per 1 minute per IP

### Security Audit Logging

#### AOP-Based Auditing
- **Aspect**: Intercepts all service methods
- **Logged Information**:
  - Username (from SecurityContext)
  - Action performed
  - Timestamp
  - Tenant ID
  - Method signature

```java
@Aspect
public class SecurityAuditAspect {
    @Before("execution(* com.ecommerce.service..*(..))")
    public void logServiceCalls(JoinPoint joinPoint) {
        // Logs all service method calls
    }
}
```

#### Sample Audit Events
```
2024-01-25 10:30:15 | user@tenant1.com | Created product | PRODUCT_CREATE
2024-01-25 10:31:22 | admin@tenant1.com | Updated user roles | USER_UPDATE
2024-01-25 10:32:45 | user@tenant2.com | Rate limit exceeded | RATE_LIMIT
2024-01-25 10:33:10 | api@system.com | OAuth login | AUTH_OAUTH2
```

### Password Security

- **Algorithm**: BCrypt with strength 12
- **Encoding**: Applied before storage
- **Validation**: Verified during authentication
- **Minimum Requirements** (enforced via validation):
  - Minimum 8 characters
  - Mix of uppercase, lowercase, digits, and special characters

### Security Headers & CORS

```java
// CORS Configuration
CorsConfiguration configuration = new CorsConfiguration();
configuration.setAllowedOrigins(Arrays.asList(
    "http://localhost:3000",
    "https://localhost:3000"
));
configuration.setAllowedMethods(Arrays.asList(
    "GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"
));
configuration.setAllowedHeaders(Arrays.asList(
    "Authorization", "Content-Type", "X-Requested-With", 
    "Accept", "X-Tenant-ID", "Origin"
));
configuration.setExposedHeaders(Arrays.asList(
    "Authorization", "X-Rate-Limit-Remaining", "X-Rate-Limit-Reset"
));
```

---

## Architecture

### System Architecture Diagram

```
┌─────────────────────────────────────────────────────┐
│              Client Applications                      │
│         (Web, Mobile, 3rd Party APIs)                │
└────────────────────┬────────────────────────────────┘
                     │
                     ↓ HTTP/HTTPS with JWT
┌─────────────────────────────────────────────────────┐
│              Spring Boot Application                  │
│                  Port: 8080                           │
├─────────────────────────────────────────────────────┤
│  Filter Chain (Execution Order)                      │
│  ┌─────────────────────────────────────────────┐    │
│  │ 1. RateLimitFilter    (Resilience4j)        │    │
│  │ 2. TenantFilter       (Extract tenant ID)   │    │
│  │ 3. JwtAuthenticationFilter (Validate JWT)   │    │
│  │ 4. Spring Security Filter Chain             │    │
│  └─────────────────────────────────────────────┘    │
├─────────────────────────────────────────────────────┤
│  Security Components                                 │
│  ┌──────────────────────────────────────────────┐   │
│  │ SecurityConfig        (Filter chains)        │   │
│  │ JwtTokenProvider      (Token generation)     │   │
│  │ CustomUserDetailsService (RBAC loading)      │   │
│  │ TenantContext         (ThreadLocal storage)  │   │
│  │ TokenBlacklistService (Redis blacklist)      │   │
│  └──────────────────────────────────────────────┘   │
├─────────────────────────────────────────────────────┤
│  Controllers & Services                              │
│  ┌──────────────────────────────────────────────┐   │
│  │ AuthController        (Login, refresh, logout)   │
│  │ UserController        (Registration, profiles)   │
│  │ ProductController     (CRUD with RBAC)      │   │
│  │ OrderController       (Order management)    │   │
│  │ Services              (Business logic)       │   │
│  │ AuditService          (Security logging)    │   │
│  └──────────────────────────────────────────────┘   │
├─────────────────────────────────────────────────────┤
│  Data Access Layer                                   │
│  ┌──────────────────────────────────────────────┐   │
│  │ JPA Repositories                             │   │
│  │ TenantAwareRoutingDataSource (Multi-tenancy) │   │
│  └──────────────────────────────────────────────┘   │
└──────────┬───────────────────────┬──────────────────┘
           │                       │
           ↓                       ↓
    ┌─────────────┐         ┌─────────────┐
    │ Shared DB   │         │  Redis      │
    │ (Users, Auth,          │ (Sessions,  │
    │  Roles)     │         │  Blacklist) │
    └─────────────┘         └─────────────┘
           │
           ├─ Tenant 1 Schema
           ├─ Tenant 2 Schema
           └─ Tenant N Schema
```

### Request Flow for Authenticated Users

```
1. User Login
   POST /api/auth/login
   {
     "email": "user@example.com",
     "password": "SecurePass123!"
   }
   ↓
   CustomUserDetailsService.loadUserByUsername()
     ├─ Verify email exists
     ├─ Verify email is verified
     └─ Load roles and authorities
   ↓
   AuthenticationManager.authenticate()
     └─ BCrypt password validation
   ↓
   JwtTokenProvider.createAccessToken()
   JwtTokenProvider.createRefreshToken()
     └─ Store refresh token in Redis
   ↓
   Return JwtResponse
   {
     "accessToken": "eyJhbGci...",
     "refreshToken": "eyJhbGci...",
     "tokenType": "Bearer"
   }

2. Protected API Request
   GET /api/products
   Header: Authorization: Bearer eyJhbGci...
   ↓
   RateLimitFilter
     └─ Check rate limit for IP/user
   ↓
   TenantFilter
     ├─ Extract JWT
     ├─ Get tenantId from claims
     └─ Set TenantContext (ThreadLocal)
   ↓
   JwtAuthenticationFilter
     ├─ Validate token signature
     ├─ Check token expiration
     ├─ Check blacklist
     └─ Set SecurityContext
   ↓
   SecurityConfig.authorizeHttpRequests()
     └─ Check @PreAuthorize annotations
   ↓
   Controller & Service
     └─ Execute business logic
   ↓
   Return Response

3. Token Refresh
   POST /api/auth/refresh
   Body: { "refreshToken": "eyJhbGci..." }
   ↓
   Validate refresh token
   ↓
   Delete old refresh token (rotation)
   ↓
   Generate new access + refresh tokens
   ↓
   Store new refresh token in Redis
   ↓
   Return new tokens

4. Logout
   POST /api/auth/logout
   Header: Authorization: Bearer eyJhbGci...
   ↓
   TokenBlacklistService.blacklistToken()
     └─ Store token in Redis until expiration
   ↓
   Clear SecurityContext
```

---

## Setup Instructions

### Prerequisites

- **Java 17+** - Download from [adoptopenjdk.com](https://adoptopenjdk.net/)
- **Maven 3.6+** - Download from [maven.apache.org](https://maven.apache.org/)
- **PostgreSQL 15+** - Database server
- **Redis** - For token blacklisting and caching
- **Docker & Docker Compose** - For containerization (optional)
- **Git** - Version control

### Installation Steps

#### 1. Clone Repository

```bash
git clone <repository-url>
cd week9-secure-ecommerce
```

#### 2. Create PostgreSQL Databases

```bash
# Connect to PostgreSQL
psql -U postgres

# Create shared database
CREATE DATABASE shared_db;

# Create tenant databases (examples)
CREATE DATABASE tenant1_db;
CREATE DATABASE tenant2_db;
CREATE DATABASE tenant3_db;

# Exit psql
\q
```

#### 3. Configure Application

Edit application.yml:

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/shared_db
    username: postgres
    password: password
    driver-class-name: org.postgresql.Driver

  jpa:
    hibernate:
      ddl-auto: update

  data:
    redis:
      host: localhost
      port: 6379

# JWT Configuration
app:
  security:
    jwt:
      secret: "bXlzdXBlcnNlY3JldGtleW15c3VwZXJzZWNyZXRrZXk="
      access-token-expiration: 900000
      refresh-token-expiration: 604800000

# OAuth2 credentials (Google/GitHub)
spring:
  security:
    oauth2:
      client:
        registration:
          google:
            client-id: YOUR_GOOGLE_CLIENT_ID
            client-secret: YOUR_GOOGLE_CLIENT_SECRET
```

#### 4. Build Project

```bash
# Maven build
mvn clean package

# Or with tests
mvn clean package -DskipTests=false
```

#### 5. Run Application

```bash
# Direct execution
mvn spring-boot:run

# Or using JAR
java -jar target/secureecommerce-0.0.1-SNAPSHOT.jar
```

**Expected Output:**
```
2024-01-25 10:30:00.123  INFO 12345 --- [main] c.ecommerce.ecommerceApplication : Started ecommerceApplication
2024-01-25 10:30:05.456  INFO 12345 --- [main] o.s.b.w.embedded.tomcat.TomcatWebServer : Tomcat started on port(s): 8080
```

#### 6. Using Docker Compose

```bash
# Start all services
docker-compose up -d

# View logs
docker-compose logs -f app

# Stop services
docker-compose down
```

#### 7. Initialize Database with Sample Data

The application will auto-create tables via Hibernate. Initialize roles:

```bash
# Access database
psql -U postgres -d shared_db

# Insert default roles
INSERT INTO role (name) VALUES ('ROLE_ADMIN');
INSERT INTO role (name) VALUES ('ROLE_VENDOR');
INSERT INTO role (name) VALUES ('ROLE_CUSTOMER');

# Verify
SELECT * FROM role;
```

#### 8. Verify Installation

```bash
# Check application is running
curl -i http://localhost:8080/actuator/health

# Expected response
{
  "status": "UP"
}
```

---

## API Endpoints

### Authentication Endpoints

#### 1. User Registration
```http
POST /api/users/register
Content-Type: application/json

{
  "email": "newuser@example.com",
  "password": "SecurePass123!",
  "tenantId": "tenant1"
}

Response: 201 Created
{
  "message": "User registered. Check console for verification link."
}
```

#### 2. Email Verification
```http
GET /api/users/verify?token=abc123def456

Response: 200 OK
{
  "message": "Email verified successfully! You can now login."
}
```

#### 3. User Login
```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "SecurePass123!"
}

Response: 200 OK
{
  "accessToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900
}
```

**Token Payload (Decoded):**
```json
{
  "sub": "user@example.com",
  "auth": "ROLE_CUSTOMER",
  "tenantId": "tenant1",
  "type": "access",
  "iat": 1706193000,
  "exp": 1706193900
}
```

#### 4. Refresh Token
```http
POST /api/auth/refresh
Content-Type: application/json

{
  "refreshToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9..."
}

Response: 200 OK
{
  "accessToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer"
}
```

#### 5. Logout
```http
POST /api/auth/logout
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...

Response: 200 OK
{
  "message": "Logged out successfully. Token blacklisted."
}
```

#### 6. OAuth2 Google Login
```http
GET /oauth2/authorization/google

Redirects to: https://accounts.google.com/o/oauth2/auth?...
After approval, receives JWT automatically
```

#### 7. OAuth2 GitHub Login
```http
GET /oauth2/authorization/github

Redirects to: https://github.com/login/oauth/authorize?...
After approval, receives JWT automatically
```

### User Management Endpoints

#### Get Current User Profile
```http
GET /api/users/me
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...

Response: 200 OK
{
  "id": 1,
  "email": "user@example.com",
  "verified": true,
  "tenantId": "tenant1",
  "roles": [
    {
      "id": 3,
      "name": "ROLE_CUSTOMER"
    }
  ]
}
```

#### List All Users (Admin Only)
```http
GET /api/users
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...

Response: 200 OK
[
  {
    "id": 1,
    "email": "user@example.com",
    "verified": true,
    "tenantId": "tenant1",
    "roles": ["ROLE_CUSTOMER"]
  },
  ...
]
```

### Product Endpoints

#### Create Product (Admin/Vendor)
```http
POST /api/products
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...
Content-Type: application/json

{
  "name": "Laptop",
  "price": 999.99,
  "description": "High-performance laptop",
  "stock": 50
}

Response: 201 Created
{
  "id": 1,
  "name": "Laptop",
  "price": 999.99,
  "vendor": {
    "id": 2,
    "email": "vendor@example.com"
  }
}
```

#### Get All Products
```http
GET /api/products?page=0&size=10
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...

Response: 200 OK
{
  "content": [
    {
      "id": 1,
      "name": "Laptop",
      "price": 999.99,
      "stock": 50
    }
  ],
  "totalElements": 1,
  "totalPages": 1
}
```

#### Search Products
```http
GET /api/products/search?name=laptop&min=500&max=2000&page=0&size=10
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...

Response: 200 OK
{
  "content": [
    {
      "id": 1,
      "name": "Laptop",
      "price": 999.99
    }
  ]
}
```

#### Delete Product (Admin Only)
```http
DELETE /api/products/1
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...

Response: 204 No Content
```

#### Low Stock Products (Vendor Only)
```http
GET /api/products/low-stock
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...

Response: 200 OK
[
  {
    "id": 5,
    "name": "Phone",
    "price": 599.99,
    "stock": 2
  }
]
```

### Order Endpoints

#### Create Order (Customer)
```http
POST /api/orders
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...
Content-Type: application/json

{
  "cartId": 1,
  "shippingAddress": "123 Main St, City",
  "paymentMethod": "CREDIT_CARD"
}

Response: 201 Created
{
  "id": 1,
  "status": "PENDING",
  "totalAmount": 2499.75,
  "createdAt": "2024-01-25T10:30:00Z"
}
```

### Payment Endpoints

#### Process Payment
```http
POST /api/payments
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...
Content-Type: application/json

{
  "orderId": 1,
  "amount": 2499.75,
  "paymentMethod": "CREDIT_CARD",
  "cardToken": "tok_visa"
}

Response: 200 OK
{
  "transactionId": "txn_abc123",
  "status": "SUCCESS",
  "amount": 2499.75
}
```

### Rate Limiting Responses

When rate limit exceeded:

```http
HTTP/1.1 429 Too Many Requests
X-Rate-Limit-Limit: 5
X-Rate-Limit-Remaining: 0
X-Rate-Limit-Reset: 1706193300
Content-Type: application/json

{
  "error": "Rate limit exceeded. Try again later.",
  "retryAfter": 47
}
```

---

## Configuration

### Application Configuration File

**File**: application.yml

```yaml
# Server Configuration
server:
  port: 8080
  servlet:
    context-path: /
  compression:
    enabled: true
    min-response-size: 1024

# Spring Boot Configuration
spring:
  # Database Configuration
  datasource:
    url: jdbc:postgresql://localhost:5432/shared_db
    username: postgres
    password: password
    driver-class-name: org.postgresql.Driver
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 20000

  # JPA/Hibernate Configuration
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    properties:
      hibernate:
        format_sql: true
        dialect: org.hibernate.dialect.PostgreSQLDialect

  # Redis Configuration
  data:
    redis:
      host: localhost
      port: 6379
      timeout: 60000ms

  # OAuth2 Configuration
  security:
    oauth2:
      client:
        registration:
          google:
            client-id: YOUR_GOOGLE_CLIENT_ID
            client-secret: YOUR_GOOGLE_CLIENT_SECRET
            scope: profile, email
            redirect-uri: "{baseUrl}/login/oauth2/code/google"

          github:
            client-id: YOUR_GITHUB_CLIENT_ID
            client-secret: YOUR_GITHUB_CLIENT_SECRET
            scope: user:email
            redirect-uri: "{baseUrl}/login/oauth2/code/github"

        provider:
          google:
            user-name-attribute: email
          github:
            user-name-attribute: email

# Custom Application Configuration
app:
  security:
    jwt:
      secret: "bXlzdXBlcnNlY3JldGtleW15c3VwZXJzZWNyZXRrZXk="
      access-token-expiration: 900000        # 15 minutes in milliseconds
      refresh-token-expiration: 604800000   # 7 days in milliseconds

# Resilience4j Rate Limiting
resilience4j:
  ratelimiter:
    instances:
      loginLimiter:
        limit-for-period: 5              # 5 requests
        limit-refresh-period: 5m         # per 5 minutes
        timeout-duration: 0              # no wait, immediate fail

      apiLimiter:
        limit-for-period: 100            # 100 requests
        limit-refresh-period: 1m         # per 1 minute
        timeout-duration: 0
```

### Environment Variables (Production)

Create `.env` file:

```bash
# Database
DB_URL=jdbc:postgresql://prod-db:5432/shared_db
DB_USERNAME=postgres
DB_PASSWORD=your_secure_password

# Security
JWT_SECRET=your_very_long_secure_secret_key
JWT_ACCESS_EXPIRY=900000
JWT_REFRESH_EXPIRY=604800000

# OAuth2
GOOGLE_CLIENT_ID=your_google_client_id
GOOGLE_CLIENT_SECRET=your_google_client_secret
GITHUB_CLIENT_ID=your_github_client_id
GITHUB_CLIENT_SECRET=your_github_client_secret

# Redis
REDIS_HOST=redis-server
REDIS_PORT=6379

# Application
SERVER_PORT=8080
ENVIRONMENT=production
```

---

## Security Implementation Details

### 1. JWT Token Provider

**File**: JwtTokenProvider.java

Key Features:
- HS512 signature algorithm
- Configurable expiration times
- Tenant ID embedded in token
- Role/authority claims
- Token validation with exception handling

### 2. JWT Authentication Filter

**File**: JwtAuthenticationFilter.java

Functionality:
- Extracts JWT from Authorization header
- Validates token signature and expiration
- Checks token blacklist
- Sets SecurityContext with authorities
- Sets TenantContext from token claims

### 3. Token Blacklist Service

**File**: TokenBlacklistService.java

Features:
- Redis-based token blacklist
- Automatic TTL based on token expiration
- O(1) lookup time

### 4. Security Configuration

**File**: SecurityConfig.java

Configuration:
- Two filter chains: API and OAuth2
- Stateless session management
- Filter ordering: RateLimitFilter → TenantFilter → JwtAuthenticationFilter
- CORS configuration
- CSRF disabled for stateless APIs

### 5. Custom OAuth2 User Service

**File**: CustomOAuth2UserService.java

Features:
- Auto-provision users on OAuth login
- Automatic email verification
- Role assignment (ROLE_CUSTOMER)
- Support for Google and GitHub

### 6. Tenant-Aware Data Routing

**File**: TenantAwareRoutingDataSource.java

Architecture:
- AbstractRoutingDataSource implementation
- ThreadLocal TenantContext lookup
- Routes queries to tenant-specific database

### 7. Rate Limiting Filter

**File**: RateLimitFilter.java

Protection:
- Per-IP rate limiting for login endpoint
- Per-user rate limiting for API endpoints
- Resilience4j integration
- Returns 429 status when exceeded

### 8. Security Audit Aspect

**File**: SecurityAuditAspect.java

Auditing:
- Intercepts all service method calls
- Logs user, action, timestamp, tenant ID
- Stores in AuditLog entity

---

## Testing & Validation

### Manual Testing with cURL

#### 1. Register New User
```bash
curl -X POST http://localhost:8080/api/users/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "testuser@example.com",
    "password": "SecurePass123!",
    "tenantId": "tenant1"
  }'

# Expected: Check console for verification token
```

#### 2. Verify Email
```bash
curl -X GET 'http://localhost:8080/api/users/verify?token=YOUR_TOKEN'

# Expected: "Email verified successfully!"
```

#### 3. Login User
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "testuser@example.com",
    "password": "SecurePass123!"
  }'

# Expected: JWT tokens in response
# Save accessToken for authenticated requests
```

#### 4. Access Protected Resource
```bash
ACCESS_TOKEN="eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9..."

curl -X GET http://localhost:8080/api/users/me \
  -H "Authorization: Bearer $ACCESS_TOKEN"

# Expected: Current user profile
```

#### 5. Refresh Token
```bash
REFRESH_TOKEN="eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9..."

curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\": \"$REFRESH_TOKEN\"}"

# Expected: New access and refresh tokens
```

#### 6. Test Rate Limiting
```bash
# Login 6 times rapidly - 6th should be rate limited
for i in {1..6}; do
  curl -X POST http://localhost:8080/api/auth/login \
    -H "Content-Type: application/json" \
    -d '{
      "email": "testuser@example.com",
      "password": "SecurePass123!"
    }'
  echo "---"
done

# 6th request: 429 Too Many Requests
```

#### 7. Test Logout & Blacklist
```bash
curl -X POST http://localhost:8080/api/auth/logout \
  -H "Authorization: Bearer $ACCESS_TOKEN"

# Try to use same token again
curl -X GET http://localhost:8080/api/users/me \
  -H "Authorization: Bearer $ACCESS_TOKEN"

# Expected: 401 Unauthorized (token blacklisted)
```

#### 8. Test OAuth2 Login
```bash
# Google Login
open "http://localhost:8080/oauth2/authorization/google"

# GitHub Login
open "http://localhost:8080/oauth2/authorization/github"
```

### Postman Collection

Import the collection for easy testing:

```json
{
  "info": {
    "name": "Secure E-commerce API",
    "version": "1.0.0"
  },
  "item": [
    {
      "name": "Auth",
      "item": [
        {
          "name": "Register",
          "request": {
            "method": "POST",
            "url": "http://localhost:8080/api/users/register"
          }
        },
        {
          "name": "Login",
          "request": {
            "method": "POST",
            "url": "http://localhost:8080/api/auth/login"
          }
        },
        {
          "name": "Refresh Token",
          "request": {
            "method": "POST",
            "url": "http://localhost:8080/api/auth/refresh"
          }
        },
        {
          "name": "Logout",
          "request": {
            "method": "POST",
            "url": "http://localhost:8080/api/auth/logout"
          }
        }
      ]
    }
  ]
}
```

### Security Test Scenarios

#### Test 1: Invalid Token Rejection
```bash
curl -X GET http://localhost:8080/api/users/me \
  -H "Authorization: Bearer invalid_token"

# Expected: 401 Unauthorized
```

#### Test 2: Expired Token Rejection
```bash
# Use token that's been in Redis for > 15 minutes
curl -X GET http://localhost:8080/api/users/me \
  -H "Authorization: Bearer expired_token"

# Expected: 401 Unauthorized
```

#### Test 3: Missing Token Rejection
```bash
curl -X GET http://localhost:8080/api/users/me

# Expected: 401 Unauthorized
```

#### Test 4: Role-Based Access Control
```bash
# Customer tries to create product (requires VENDOR/ADMIN)
curl -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer customer_token" \
  -H "Content-Type: application/json" \
  -d '{"name": "Product"}'

# Expected: 403 Forbidden
```

#### Test 5: SQL Injection Prevention
```bash
curl -X GET "http://localhost:8080/api/products/search?name='; DROP TABLE users; --"

# Expected: No SQL execution, safe error message
```

#### Test 6: XSS Attack Prevention
```bash
curl -X POST http://localhost:8080/api/users/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "<script>alert(\"xss\")</script>@example.com",
    "password": "SecurePass123!"
  }'

# Expected: Input validation error or sanitization
```

---

## Security Best Practices

### 1. Input Validation

All DTOs use Jakarta Validation annotations:

```java
@Entity
public class User {
    @Column(unique = true, nullable = false)
    @Email
    private String email;

    @Column(nullable = false)
    @Size(min = 8, max = 255)
    private String password;
}
```

### 2. Password Security

- **Algorithm**: BCrypt with strength 12
- **Storage**: Never store plain text passwords
- **Validation**: Verified during authentication
- **Reset**: Email-based token with timeout

```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
}
```

### 3. Token Security

- **Signature**: HS512 algorithm with 512-bit key
- **Expiration**: Access tokens expire in 15 minutes
- **Rotation**: Refresh tokens rotate on each refresh
- **Blacklist**: Invalidated tokens stored in Redis

### 4. Multi-Tenancy Isolation

- **Database Level**: Schema separation per tenant
- **Query Level**: All queries filtered by tenant ID
- **Runtime**: ThreadLocal TenantContext prevents leakage
- **Token**: Tenant ID embedded in JWT

### 5. API Rate Limiting

- **Protection**: Against brute force and DDoS
- **Implementation**: Resilience4j with configurable limits
- **Monitoring**: X-Rate-Limit-* headers in response
- **Fallback**: Circuit breaker on failure

### 6. CORS Configuration

```java
CorsConfiguration configuration = new CorsConfiguration();
configuration.setAllowedOrigins(APPROVED_ORIGINS);
configuration.setAllowCredentials(true);
configuration.setMaxAge(3600L);
```

### 7. Security Headers

```yaml
# Implemented via filters
Strict-Transport-Security: max-age=31536000; includeSubDomains
X-Content-Type-Options: nosniff
X-Frame-Options: DENY
X-XSS-Protection: 1; mode=block
```

### 8. Audit Logging

All security-relevant events logged:
- User authentication attempts
- Authorization failures
- Data access
- Configuration changes
- Admin operations

### 9. Error Handling

Secure error messages (no information leakage):

```java
throw new UsernameNotFoundException("User not found");
// vs vulnerable: "Email not found in database"
```

### 10. Secrets Management

**Never commit secrets to version control:**

```bash
# .gitignore
application-prod.yml
application-secrets.yml
.env
*.key
*.pem
```

Use environment variables in production:

```yaml
# application.yml
app:
  security:
    jwt:
      secret: ${JWT_SECRET}  # From environment variable
```

---

## Project Structure

```
week9-secure-ecommerce/
│
├── src/main/java/com/ecommerce/
│   ├── ecommerceApplication.java                    # Main Spring Boot app
│   │
│   ├── controller/
│   │   ├── AuthController.java                      # Login, refresh, logout
│   │   ├── UserController.java                      # Registration, profiles
│   │   ├── ProductController.java                   # CRUD with RBAC
│   │   ├── OrderController.java                     # Order management
│   │   ├── CartController.java                      # Shopping cart
│   │   ├── PaymentController.java                   # Payment processing
│   │   ├── ReviewController.java                    # Product reviews
│   │   ├── GlobalExceptionHandler.java              # Centralized error handling
│   │   └── TestController.java                      # Test endpoints
│   │
│   ├── model/
│   │   ├── dto/
│   │   │   ├── LoginRequest.java                    # Login credentials
│   │   │   ├── JwtResponse.java                     # Token response
│   │   │   └── UserRegisterRequest.java             # Registration data
│   │   │
│   │   ├── entity/
│   │   │   ├── User.java                            # User entity with roles
│   │   │   ├── Role.java                            # Role entity (RBAC)
│   │   │   ├── Product.java                         # Product entity
│   │   │   ├── Order.java                           # Order entity
│   │   │   ├── OrderItem.java                       # Order items
│   │   │   ├── Cart.java                            # Shopping cart
│   │   │   ├── CartItem.java                        # Cart items
│   │   │   ├── Payment.java                         # Payment records
│   │   │   ├── Review.java                          # Product reviews
│   │   │   └── AuditLog.java                        # Audit trail
│   │   │
│   │   └── enums/
│   │       ├── UserStatus.java                      # User status enum
│   │       └── Permission.java                      # Permission enum
│   │
│   ├── repository/
│   │   ├── UserRepository.java                      # User queries
│   │   ├── RoleRepository.java                      # Role queries
│   │   ├── ProductRepository.java                   # Product queries
│   │   ├── OrderRepository.java                     # Order queries
│   │   ├── CartRepository.java                      # Cart queries
│   │   ├── CartItemRepository.java                  # CartItem queries
│   │   ├── PaymentRepository.java                   # Payment queries
│   │   ├── ReviewRepository.java                    # Review queries
│   │   └── AuditLogRepository.java                  # Audit queries
│   │
│   ├── service/
│   │   ├── ProductService.java                      # Product business logic
│   │   ├── OrderService.java                        # Order processing
│   │   ├── CartService.java                         # Cart management
│   │   ├── PaymentService.java                      # Payment processing
│   │   ├── ReviewService.java                       # Review management
│   │   └── AuditService.java                        # Audit logging
│   │
│   └── security/
│       ├── CustomUserDetailsService.java            # RBAC user loading
│       │
│       ├── config/
│       │   ├── SecurityConfig.java                  # Security filter chains
│       │   ├── PasswordConfig.java                  # BCrypt configuration
│       │   └── JwtConfig.java                       # JWT bean definitions
│       │
│       ├── jwt/
│       │   ├── JwtTokenProvider.java                # Token generation & validation
│       │   ├── JwtAuthenticationFilter.java         # JWT extraction & validation
│       │   └── TokenBlacklistService.java           # Token blacklist management
│       │
│       ├── oauth2/
│       │   ├── CustomOAuth2UserService.java         # OAuth2 user auto-provisioning
│       │   └── OAuth2AuthenticationSuccessHandler.java # Post-OAuth2 auth handler
│       │
│       ├── multitenancy/
│       │   ├── TenantContext.java                   # ThreadLocal tenant holder
│       │   ├── TenantFilter.java                    # Tenant extraction from JWT
│       │   └── TenantAwareRoutingDataSource.java   # Multi-tenant data routing
│       │
│       ├── ratelimit/
│       │   └── RateLimitFilter.java                 # Resilience4j rate limiting
│       │
│       ├── validation/
│       │   └── (Custom validators)
│       │
│       └── audit/
│           ├── SecurityAuditAspect.java             # AOP-based audit logging
│           └── SecurityEvent.java                   # Audit event model
│
├── src/main/resources/
│   ├── application.yml                              # Main configuration
│   ├── oauth2-credentials.yml                       # OAuth2 client credentials
│   ├── static/                                      # Static resources
│   └── templates/                                   # Thymeleaf templates
│
├── src/test/java/com/ecommerce/
│   ├── security/
│   │   ├── JwtTokenTest.java                        # JWT tests
│   │   └── SecurityIntegrationTest.java             # Security integration tests
│   │
│   └── controller/
│       └── AuthControllerTest.java                  # Auth endpoint tests
│
├── docker-compose.yml                               # Multi-service orchestration
├── Dockerfile                                       # Container image definition
├── pom.xml                                          # Maven dependencies
├── mvnw / mvnw.cmd                                 # Maven wrapper
└── README.md                                        # This file
```

---

## Troubleshooting

### Issue 1: "Invalid JWT signature"

**Symptom**: Login fails with JWT signature error

**Cause**: JWT secret mismatch between configuration and token generation

**Solution**:
```yaml
# Ensure same secret used everywhere
app:
  security:
    jwt:
      secret: "bXlzdXBlcnNlY3JldGtleW15c3VwZXJzZWNyZXRrZXk="  # Base64 encoded
```

### Issue 2: "User not found" during login

**Symptom**: Login fails with "User not found" error

**Cause**: User not registered or email not verified

**Solution**:
```bash
# Verify user is registered
psql -U postgres -d shared_db
SELECT * FROM users WHERE email = 'user@example.com';

# If not verified, manually verify
UPDATE users SET verified = true 
WHERE email = 'user@example.com';
```

### Issue 3: "TokenExpiredException"

**Symptom**: API requests fail with token expired error

**Cause**: Access token exceeded 15-minute expiration

**Solution**: Use refresh token to get new access token
```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\": \"$REFRESH_TOKEN\"}"
```

### Issue 4: PostgreSQL connection refused

**Symptom**: "refused to connect" error

**Cause**: PostgreSQL not running or wrong connection details

**Solution**:
```bash
# Start PostgreSQL
sudo systemctl start postgresql  # Linux
brew services start postgresql   # macOS
net start PostgreSQL15           # Windows

# Verify connection
psql -U postgres -h localhost
```

### Issue 5: Rate limit unexpectedly triggered

**Symptom**: Receiving 429 Too Many Requests on valid requests

**Cause**: Rate limit configuration or incorrect IP detection

**Solution**:
```yaml
# Adjust rate limit configuration
resilience4j:
  ratelimiter:
    instances:
      loginLimiter:
        limit-for-period: 10      # Increase limit
        limit-refresh-period: 10m  # Increase window
```

### Issue 6: Redis connection failed

**Symptom**: Redis connection error, tokens not blacklisting

**Cause**: Redis not running or wrong configuration

**Solution**:
```bash
# Start Redis
redis-server                     # Linux/macOS
redis-server.exe                 # Windows

# Test connection
redis-cli ping                   # Should return PONG

# Verify configuration
curl http://localhost:8080/actuator/metrics/redis
```

### Issue 7: OAuth2 callback URL mismatch

**Symptom**: "Redirect URI mismatch" during OAuth2 login

**Cause**: Registered callback URL doesn't match application URL

**Solution**: Update OAuth2 credentials
```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          google:
            redirect-uri: "http://localhost:8080/login/oauth2/code/google"
```

And update in Google/GitHub developer console to match.

### Issue 8: "Tenant not found" or multi-tenancy issues

**Symptom**: Multi-tenant routing fails

**Cause**: Tenant ID not in JWT or database schema missing

**Solution**:
```bash
# Verify tenant ID in JWT
curl http://localhost:8080/api/users/me \
  -H "Authorization: Bearer $TOKEN" | jq '.tenantId'

# Ensure tenant schema exists
psql -U postgres
\c shared_db
SELECT schema_name FROM information_schema.schemata;
```

---

## Sample Output

### Successful Registration and Login Flow

```
=== USER REGISTRATION ===
POST /api/users/register
{
  "email": "john@example.com",
  "password": "SecurePass123!",
  "tenantId": "tenant1"
}

Response: 201 Created
"User registered. Check console for verification link."

Verification link: http://localhost:8080/api/users/verify?token=550e8400-e29b-41d4-a716-446655440000

---

=== EMAIL VERIFICATION ===
GET /api/users/verify?token=550e8400-e29b-41d4-a716-446655440000

Response: 200 OK
"Email verified successfully! You can now login."

---

=== USER LOGIN ===
POST /api/auth/login
{
  "email": "john@example.com",
  "password": "SecurePass123!"
}

Response: 200 OK
{
  "accessToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJqb2huQGV4YW1wbGUuY29tIiwi...",
  "refreshToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJqb2huQGV4YW1wbGUuY29tIiwi...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": 1,
    "email": "john@example.com",
    "roles": ["ROLE_CUSTOMER"],
    "tenantId": "tenant1"
  }
}

---

=== ACCESS PROTECTED RESOURCE ===
GET /api/users/me
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...

Response: 200 OK
{
  "id": 1,
  "email": "john@example.com",
  "verified": true,
  "tenantId": "tenant1",
  "enabled": true,
  "roles": [
    {
      "id": 3,
      "name": "ROLE_CUSTOMER"
    }
  ]
}

---

=== TOKEN REFRESH ===
POST /api/auth/refresh
{
  "refreshToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9..."
}

Response: 200 OK
{
  "accessToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer"
}

---

=== USER LOGOUT ===
POST /api/auth/logout
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...

Response: 200 OK
Token blacklisted and removed from system

---

=== ATTEMPT TO REUSE BLACKLISTED TOKEN ===
GET /api/users/me
Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...

Response: 401 Unauthorized
"Token has been blacklisted"
```

### Role-Based Access Control Test

```
=== CUSTOMER TRIES TO CREATE PRODUCT ===
POST /api/products
Authorization: Bearer <customer_token>
{
  "name": "Laptop",
  "price": 999.99
}

Response: 403 Forbidden
{
  "error": "Access denied",
  "message": "Customer role cannot create products"
}

---

=== VENDOR CREATES PRODUCT ===
POST /api/products
Authorization: Bearer <vendor_token>
{
  "name": "Laptop",
  "price": 999.99,
  "stock": 50
}

Response: 201 Created
{
  "id": 1,
  "name": "Laptop",
  "price": 999.99,
  "stock": 50,
  "vendor": {
    "id": 2,
    "email": "vendor@example.com"
  },
  "createdAt": "2024-01-25T10:30:00Z"
}

---

=== ADMIN LISTS ALL USERS ===
GET /api/users
Authorization: Bearer <admin_token>

Response: 200 OK
[
  {
    "id": 1,
    "email": "john@example.com",
    "verified": true,
    "tenantId": "tenant1",
    "roles": ["ROLE_CUSTOMER"]
  },
  {
    "id": 2,
    "email": "vendor@example.com",
    "verified": true,
    "tenantId": "tenant1",
    "roles": ["ROLE_VENDOR"]
  },
  {
    "id": 3,
    "email": "admin@example.com",
    "verified": true,
    "tenantId": "tenant1",
    "roles": ["ROLE_ADMIN"]
  }
]

---

=== CUSTOMER TRIES TO LIST ALL USERS ===
GET /api/users
Authorization: Bearer <customer_token>

Response: 403 Forbidden
{
  "error": "Access denied",
  "message": "ADMIN role required"
}
```

### Rate Limiting Test

```
=== RAPID LOGIN ATTEMPTS ===
Loop: POST /api/auth/login (6 times in 30 seconds)

Attempt 1: 200 OK
Attempt 2: 200 OK
Attempt 3: 200 OK
Attempt 4: 200 OK
Attempt 5: 200 OK
Attempt 6: 429 Too Many Requests

Response (429):
{
  "error": "Rate limit exceeded",
  "message": "Too many login attempts. Try again later.",
  "retryAfter": 240
}

Headers:
X-Rate-Limit-Limit: 5
X-Rate-Limit-Remaining: 0
X-Rate-Limit-Reset: 1706193900
```

### Multi-Tenancy Test

```
=== TENANT1 USER ACCESSES DATA ===
GET /api/products
Authorization: Bearer <tenant1_token>
Token contains: {"tenantId": "tenant1", ...}

Response: 200 OK
[
  Products from TENANT1 schema only
  {
    "id": 1,
    "name": "Product A",
    "vendor": {"email": "vendor@tenant1.com"}
  }
]

---

=== TENANT2 USER SAME REQUEST ===
GET /api/products
Authorization: Bearer <tenant2_token>
Token contains: {"tenantId": "tenant2", ...}

Response: 200 OK
[
  Products from TENANT2 schema only
  {
    "id": 101,
    "name": "Product B",
    "vendor": {"email": "vendor@tenant2.com"}
  }
]

---

=== ATTEMPT CROSS-TENANT ACCESS ===
GET /api/products/1
Authorization: Bearer <tenant2_token>
(Requesting TENANT1's product ID 1 from TENANT2 user)

Response: 404 Not Found
(TENANT2 schema has no product with ID 1)
```

---

## Additional Resources

### Documentation
- [Spring Security Documentation](https://spring.io/projects/spring-security/)
- [JJWT Library Documentation](https://github.com/jpadilla/pyjwt)
- [Spring OAuth2 Guide](https://spring.io/guides/tutorials/spring-boot-oauth2/)
- [Resilience4j Rate Limiting](https://resilience4j.readme.io/docs/rate-limiter)
- [OWASP Security Guidelines](https://owasp.org/)

### Testing Tools
- [Postman](https://www.postman.com/) - API testing
- [OWASP ZAP](https://www.zaproxy.org/) - Security scanning
- [Insomnia](https://insomnia.rest/) - REST client
- [JUnit 5](https://junit.org/junit5/) - Unit testing

### Related Articles
- [JWT Best Practices](https://tools.ietf.org/html/rfc7519)
- [OWASP RBAC](https://owasp.org/www-community/attacks/Role-based_access_control)
- [Multi-tenancy Patterns](https://en.wikipedia.org/wiki/Multitenancy)

---