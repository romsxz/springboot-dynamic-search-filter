# Spring Boot Dynamic Search Filter

A production-ready implementation of **dynamic query filtering** using **JPA Specifications (Criteria API)** — the industry standard for flexible, type-safe database querying in Spring Boot applications.

---

## Table of Contents

1. [Overview](#overview)
2. [Technology Stack](#technology-stack)
3. [Project Structure](#project-structure)
4. [How Dynamic Search Works](#how-dynamic-search-works)
5. [Supported Filter Operations](#supported-filter-operations)
6. [API Endpoints](#api-endpoints)
7. [API Workflow](#api-workflow)
8. [Running the Application](#running-the-application)
9. [Swagger UI](#swagger-ui)
10. [Running Tests](#running-tests)
11. [Example Requests](#example-requests)
12. [Advantages & Industry Best Practices Applied](#advantages--industry-best-practices-applied)
13. [Scaling to Production](#scaling-to-production)

---

## Overview

This project demonstrates how to build a **flexible, reusable dynamic search filter** that allows clients to construct complex database queries at runtime by specifying:

- **What field** to filter on (e.g., `name`, `price`, `status`)
- **What operation** to apply (e.g., `EQ`, `LIKE`, `BETWEEN`, `IN`)
- **What value(s)** to compare against
- **How filters combine** (AND / OR logic)
- **How results are sorted and paginated**

No new code is needed to add a new filter — just send a different JSON payload.

---

## Technology Stack

| Technology             | Version | Purpose                           |
|------------------------|---------|-----------------------------------|
| Spring Boot            | 3.4.0   | Application framework             |
| Java                   | 17      | Language (LTS)                    |
| Spring Data JPA        | 3.4.x   | ORM + Specification API           |
| Hibernate              | 6.x     | JPA implementation                |
| H2 Database            | 2.x     | In-memory database (demo)         |
| SpringDoc OpenAPI      | 2.7.0   | Swagger UI                        |
| Lombok                 | 1.18.x  | Boilerplate reduction             |
| JUnit 5                | 5.x     | Unit & integration testing        |
| Mockito                | 5.x     | Mocking framework                 |
| Maven                  | 3.x     | Build tool                        |

---

## Project Structure

```
src/
├── main/
│   ├── java/com/example/dynamicsearch/
│   │   ├── DynamicSearchFilterApplication.java   # Entry point
│   │   │
│   │   ├── config/
│   │   │   └── OpenApiConfig.java               # Swagger / OpenAPI config
│   │   │
│   │   ├── controller/
│   │   │   └── ProductController.java           # REST endpoints
│   │   │
│   │   ├── dto/
│   │   │   ├── ApiResponse.java                 # Generic response wrapper
│   │   │   ├── FilterCriteria.java              # Single filter definition
│   │   │   ├── PageResponse.java                # Paginated response wrapper
│   │   │   ├── ProductRequest.java              # Create/update payload
│   │   │   ├── ProductResponse.java             # Read payload
│   │   │   └── SearchRequest.java               # Dynamic search payload
│   │   │
│   │   ├── entity/
│   │   │   └── Product.java                     # JPA entity
│   │   │
│   │   ├── enums/
│   │   │   ├── FilterOperation.java             # Supported filter ops
│   │   │   └── ProductStatus.java               # ACTIVE / INACTIVE / DISCONTINUED
│   │   │
│   │   ├── exception/
│   │   │   ├── GlobalExceptionHandler.java      # Centralized error handling
│   │   │   └── ResourceNotFoundException.java   # 404 exception
│   │   │
│   │   ├── repository/
│   │   │   └── ProductRepository.java           # JpaRepository + JpaSpecificationExecutor
│   │   │
│   │   ├── service/
│   │   │   ├── ProductService.java              # Service interface
│   │   │   └── impl/
│   │   │       └── ProductServiceImpl.java      # Service implementation
│   │   │
│   │   └── specification/
│   │       ├── GenericSpecification.java        # Core: builds JPA predicates
│   │       └── SpecificationBuilder.java        # Fluent builder (AND/OR)
│   │
│   └── resources/
│       ├── application.properties               # App configuration
│       └── data.sql                             # 25 seed products
│
└── test/
    └── java/com/example/dynamicsearch/
        ├── DynamicSearchFilterApplicationTests.java           # Context load test
        ├── controller/
        │   └── ProductControllerTest.java                     # @WebMvcTest + Mockito
        ├── service/
        │   └── ProductServiceTest.java                        # @ExtendWith(Mockito)
        └── specification/
            └── ProductSpecificationIntegrationTest.java       # @DataJpaTest
```

---

## How Dynamic Search Works

### Architecture

```
HTTP Client
    │
    ▼
ProductController
    │  POST /api/v1/products/search
    │  Body: SearchRequest { filters, logicalOperator, sortBy, sortDirection, page, size }
    │
    ▼
ProductServiceImpl
    │  Iterates filters, builds specification
    │
    ▼
SpecificationBuilder
    │  Combines multiple GenericSpecification instances with AND/OR
    │
    ▼
GenericSpecification (implements Specification<T>)
    │  .toPredicate(root, query, criteriaBuilder)
    │  Resolves field path → detects Java type → converts value → builds Predicate
    │
    ▼
JPA / Hibernate (Criteria API)
    │  Generates type-safe SQL WHERE clause
    │
    ▼
H2 / Database
```

### Core Class: `GenericSpecification`

```java
public class GenericSpecification<T> implements Specification<T> {
    private final FilterCriteria criteria;

    @Override
    public Predicate toPredicate(Root<T> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
        Path<?> path = resolvePath(root, criteria.getField()); // supports nested: "address.city"
        Class<?> fieldType = path.getJavaType();               // detect field type at runtime

        return switch (criteria.getOperation()) {
            case EQ    -> cb.equal(path, convertValue(criteria.getValue(), fieldType));
            case LIKE  -> cb.like(cb.lower(path), "%" + value.toLowerCase() + "%");
            case BETWEEN -> cb.between(path, lower, upper);
            // ... all 13 operations
        };
    }
}
```

**Key insight:** `getJavaType()` on the JPA `Path` tells us the real field type at runtime (`BigDecimal`, `Integer`, `ProductStatus` enum, etc.), so we can safely convert the JSON-deserialized value before comparison.

### The Request Object

```json
{
  "filters": [
    {
      "field": "name",
      "operation": "LIKE",
      "value": "iPhone"
    },
    {
      "field": "price",
      "operation": "BETWEEN",
      "value": 500,
      "valueTo": 1500
    },
    {
      "field": "status",
      "operation": "IN",
      "values": ["ACTIVE"]
    }
  ],
  "logicalOperator": "AND",
  "sortBy": "price",
  "sortDirection": "ASC",
  "page": 0,
  "size": 10
}
```

---

## Supported Filter Operations

| Operation      | Description                      | Applicable Field Types     | Required Fields         |
|----------------|----------------------------------|----------------------------|-------------------------|
| `EQ`           | Equals                           | All                        | `field`, `value`        |
| `NE`           | Not equals                       | All                        | `field`, `value`        |
| `LIKE`         | Contains (case-insensitive)      | String                     | `field`, `value`        |
| `STARTS_WITH`  | Starts with (case-insensitive)   | String                     | `field`, `value`        |
| `ENDS_WITH`    | Ends with (case-insensitive)     | String                     | `field`, `value`        |
| `GT`           | Greater than                     | Number, Date               | `field`, `value`        |
| `GTE`          | Greater than or equal            | Number, Date               | `field`, `value`        |
| `LT`           | Less than                        | Number, Date               | `field`, `value`        |
| `LTE`          | Less than or equal               | Number, Date               | `field`, `value`        |
| `BETWEEN`      | Between two values (inclusive)   | Number, Date               | `field`, `value`, `valueTo` |
| `IN`           | In a list of values              | All                        | `field`, `values`       |
| `IS_NULL`      | Field is null                    | All                        | `field`                 |
| `IS_NOT_NULL`  | Field is not null                | All                        | `field`                 |

### Filterable Fields on `Product`

| Field         | Type           | Example Values                    |
|---------------|----------------|-----------------------------------|
| `id`          | Long           | `1`, `42`                         |
| `name`        | String         | `"iPhone"`, `"Pro"`               |
| `category`    | String         | `"Electronics"`, `"Audio"`        |
| `brand`       | String         | `"Apple"`, `"Sony"`, `"Samsung"`  |
| `price`       | BigDecimal     | `999.99`, `1500`                  |
| `quantity`    | Integer        | `50`, `0`                         |
| `status`      | Enum (String)  | `"ACTIVE"`, `"INACTIVE"`, `"DISCONTINUED"` |
| `description` | String         | `"flagship"`, `"camera"`          |
| `createdAt`   | LocalDateTime  | `"2024-01-15T10:30:00"`           |
| `updatedAt`   | LocalDateTime  | `"2024-01-15T10:30:00"`           |

---

## API Endpoints

| Method | Endpoint                    | Description                              |
|--------|-----------------------------|------------------------------------------|
| GET    | `/api/v1/products`          | Get all products (paginated)             |
| GET    | `/api/v1/products/{id}`     | Get product by ID                        |
| POST   | `/api/v1/products`          | Create a new product                     |
| PUT    | `/api/v1/products/{id}`     | Update an existing product               |
| DELETE | `/api/v1/products/{id}`     | Delete a product                         |
| POST   | `/api/v1/products/search`   | **Dynamic search with filter criteria**  |

### Standard Response Envelope

Every endpoint returns the same consistent structure:

```json
{
  "success": true,
  "message": "Products retrieved successfully",
  "data": { ... },
  "timestamp": "2024-01-15T10:30:00"
}
```

### Paginated Response (inside `data`)

```json
{
  "content": [ ... ],
  "pageNumber": 0,
  "pageSize": 10,
  "totalElements": 25,
  "totalPages": 3,
  "first": true,
  "last": false
}
```

---

## API Workflow

### 1. Create a Product

```http
POST /api/v1/products
Content-Type: application/json

{
  "name": "iPhone 15 Pro",
  "category": "Electronics",
  "brand": "Apple",
  "price": 999.99,
  "quantity": 50,
  "status": "ACTIVE",
  "description": "Apple flagship smartphone"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "message": "Product created successfully",
  "data": {
    "id": 1,
    "name": "iPhone 15 Pro",
    "category": "Electronics",
    "brand": "Apple",
    "price": 999.99,
    "quantity": 50,
    "status": "ACTIVE",
    "description": "Apple flagship smartphone",
    "createdAt": "2024-01-15T10:30:00",
    "updatedAt": "2024-01-15T10:30:00"
  },
  "timestamp": "2024-01-15T10:30:00"
}
```

---

### 2. Dynamic Search — Scenario Examples

#### Scenario A: Products in "Electronics" category, sorted by price

```http
POST /api/v1/products/search
Content-Type: application/json

{
  "filters": [
    { "field": "category", "operation": "EQ", "value": "Electronics" }
  ],
  "sortBy": "price",
  "sortDirection": "ASC",
  "page": 0,
  "size": 10
}
```

**SQL generated:**
```sql
SELECT * FROM products WHERE category = 'Electronics' ORDER BY price ASC LIMIT 10
```

---

#### Scenario B: Price range filter (BETWEEN)

```http
POST /api/v1/products/search

{
  "filters": [
    { "field": "price", "operation": "BETWEEN", "value": 200, "valueTo": 500 }
  ],
  "sortBy": "price",
  "sortDirection": "ASC"
}
```

**SQL generated:**
```sql
SELECT * FROM products WHERE price BETWEEN 200 AND 500 ORDER BY price ASC
```

---

#### Scenario C: Multi-filter with AND (Apple products, ACTIVE, price ≤ $1500)

```http
POST /api/v1/products/search

{
  "filters": [
    { "field": "brand",  "operation": "EQ",  "value": "Apple"  },
    { "field": "status", "operation": "EQ",  "value": "ACTIVE" },
    { "field": "price",  "operation": "LTE", "value": 1500     }
  ],
  "logicalOperator": "AND",
  "sortBy": "price",
  "sortDirection": "ASC"
}
```

**SQL generated:**
```sql
SELECT * FROM products
WHERE brand = 'Apple'
  AND status = 'ACTIVE'
  AND price <= 1500
ORDER BY price ASC
```

---

#### Scenario D: IN filter (multiple statuses)

```http
POST /api/v1/products/search

{
  "filters": [
    { "field": "status", "operation": "IN", "values": ["ACTIVE", "INACTIVE"] }
  ]
}
```

**SQL generated:**
```sql
SELECT * FROM products WHERE status IN ('ACTIVE', 'INACTIVE')
```

---

#### Scenario E: OR logic (Apple OR Sony)

```http
POST /api/v1/products/search

{
  "filters": [
    { "field": "brand", "operation": "EQ", "value": "Apple" },
    { "field": "brand", "operation": "EQ", "value": "Sony"  }
  ],
  "logicalOperator": "OR"
}
```

**SQL generated:**
```sql
SELECT * FROM products WHERE brand = 'Apple' OR brand = 'Sony'
```

---

#### Scenario F: Text search (LIKE)

```http
POST /api/v1/products/search

{
  "filters": [
    { "field": "name",   "operation": "LIKE", "value": "pro" },
    { "field": "status", "operation": "EQ",   "value": "ACTIVE" }
  ],
  "logicalOperator": "AND",
  "sortBy": "name",
  "sortDirection": "ASC"
}
```

**SQL generated:**
```sql
SELECT * FROM products WHERE LOWER(name) LIKE '%pro%' AND status = 'ACTIVE' ORDER BY name ASC
```

---

### 3. Get All Products (Paginated)

```http
GET /api/v1/products?page=0&size=5&sortBy=price&sortDirection=DESC
```

---

### 4. Get Product by ID

```http
GET /api/v1/products/1
```

**Error (404):**
```json
{
  "success": false,
  "message": "Product not found with id: '99'",
  "data": null,
  "timestamp": "2024-01-15T10:30:00"
}
```

---

### 5. Update a Product

```http
PUT /api/v1/products/1
Content-Type: application/json

{
  "name": "iPhone 15 Pro Max",
  "category": "Electronics",
  "brand": "Apple",
  "price": 1199.99,
  "quantity": 30,
  "status": "ACTIVE",
  "description": "Updated description"
}
```

---

### 6. Delete a Product

```http
DELETE /api/v1/products/1
```

---

## Running the Application

### Prerequisites

- Java 17+
- Maven 3.6+

### Steps

```bash
# Clone / navigate to project
cd springboot-dynamic-search-filter

# Build the project
mvn clean install

# Run the application
mvn spring-boot:run
```

The application starts on **http://localhost:8080** and seeds 25 products on startup.

---

## Swagger UI

Once the application is running, access the interactive API documentation:

| URL                                     | Description                  |
|-----------------------------------------|------------------------------|
| http://localhost:8080/swagger-ui.html   | **Swagger UI (primary)**     |
| http://localhost:8080/api-docs          | OpenAPI JSON spec            |
| http://localhost:8080/h2-console        | H2 database console          |

**H2 Console connection settings:**
- JDBC URL: `jdbc:h2:mem:productdb`
- Username: `sa`
- Password: *(empty)*

---

## Running Tests

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=ProductServiceTest
mvn test -Dtest=ProductControllerTest
mvn test -Dtest=ProductSpecificationIntegrationTest

# Run with coverage report
mvn test jacoco:report
```

### Test Coverage

| Test Class                              | Type              | Framework           | What it Tests                          |
|-----------------------------------------|-------------------|---------------------|----------------------------------------|
| `ProductServiceTest`                    | Unit              | Mockito             | Business logic, exception handling     |
| `ProductControllerTest`                 | Unit (web layer)  | MockMvc + Mockito   | HTTP status codes, JSON structure      |
| `ProductSpecificationIntegrationTest`   | Integration       | @DataJpaTest + H2   | All 13 filter operations, SQL correctness |
| `DynamicSearchFilterApplicationTests`   | Smoke             | @SpringBootTest     | Context loads correctly               |

---

## Example Requests

You can test all scenarios directly in Swagger UI. The `/search` endpoint includes **5 pre-built examples** in the request body dropdown.

### cURL Examples

```bash
# Get all products
curl http://localhost:8080/api/v1/products

# Search: Electronics under $1000
curl -X POST http://localhost:8080/api/v1/products/search \
  -H "Content-Type: application/json" \
  -d '{
    "filters": [
      { "field": "category", "operation": "EQ",  "value": "Electronics" },
      { "field": "price",    "operation": "LTE", "value": 1000 }
    ],
    "logicalOperator": "AND",
    "sortBy": "price",
    "sortDirection": "ASC",
    "page": 0,
    "size": 10
  }'
```

---

## Advantages & Industry Best Practices Applied

### 1. JPA Specifications (Criteria API) — Industry Standard Pattern
The `Specification` interface (Spring Data JPA) implements the **Specification design pattern** from *Domain-Driven Design*. It decouples query construction from the repository, making filters:
- **Composable** — combine any number with AND/OR
- **Reusable** — same specification works across different query contexts
- **Type-safe** — compile-time checked, no raw SQL strings

### 2. Generic & Reusable Architecture
`GenericSpecification<T>` and `SpecificationBuilder<T>` are not tied to `Product`. They work with **any JPA entity** — just change `<T>`. Adding a new entity (e.g., `Order`, `Customer`) to your search infrastructure requires zero new specification code.

### 3. Runtime Type Resolution
The specification resolves the entity field's Java type via `path.getJavaType()` and automatically converts JSON values (Integer, Double, String) to the correct target type (BigDecimal, Enum, LocalDateTime). This prevents runtime `ClassCastException` and eliminates manual type-casting code.

### 4. Clean Architecture (Layered Design)
```
Controller  →  Service  →  Repository  →  Database
                ↑
         SpecificationBuilder
```
Each layer has a single responsibility. The controller handles HTTP, the service orchestrates business logic, and the specification layer handles dynamic query construction.

### 5. Consistent API Response Structure
Every endpoint returns `ApiResponse<T>` with `success`, `message`, `data`, and `timestamp`. This is a widespread enterprise standard for:
- Consistent client-side error handling
- Easier API versioning
- Predictable response parsing

### 6. Pagination & Sorting Built-In
All list endpoints support `page`, `size`, `sortBy`, `sortDirection`. This prevents loading all records into memory and aligns with REST pagination best practices.

### 7. Bean Validation (JSR-380)
`ProductRequest` uses `@NotBlank`, `@NotNull`, `@DecimalMin`, `@Size` annotations. `GlobalExceptionHandler` catches `MethodArgumentNotValidException` and returns structured field-level error messages.

### 8. Comprehensive Test Pyramid
- **Unit tests** (Mockito): fast, isolated, test business logic without DB
- **Web layer tests** (@WebMvcTest): test HTTP behavior without a full context
- **Integration tests** (@DataJpaTest): verify actual SQL generation against H2

### 9. Separation of DTOs from Entities
Request/response DTOs (`ProductRequest`, `ProductResponse`) are kept separate from the JPA entity. This prevents accidental exposure of internal entity state and decouples the API contract from the database schema.

### 10. Transactional Boundaries
`@Transactional(readOnly = true)` on read operations allows Hibernate/JDBC to apply read-only optimizations (e.g., no dirty checking, possible read replica routing in production).

### 11. Structured Logging
`@Slf4j` with contextual log messages at each service method. Logs include operation type and key identifiers, enabling efficient troubleshooting in production.

---

## Scaling to Production

### Database
| Concern             | Recommendation                                                         |
|---------------------|------------------------------------------------------------------------|
| In-memory → real DB | Replace H2 with **PostgreSQL** or **MySQL**; update `application.properties` |
| Connection pooling  | **HikariCP** (included with Spring Boot) — tune `maximum-pool-size`   |
| Indexing            | Add `@Index` on frequently filtered columns (`category`, `brand`, `status`, `price`) |
| DDL management      | Use **Flyway** or **Liquibase** instead of `hibernate.ddl-auto`       |

### Performance
| Concern            | Recommendation                                                         |
|--------------------|------------------------------------------------------------------------|
| N+1 queries        | Use `JOIN FETCH` or `@EntityGraph` for associations                   |
| Large result sets  | Keep `size` capped (e.g., max 100); validate in controller             |
| Repeated queries   | Add **Spring Cache** (`@Cacheable`) with Redis for hot queries         |
| Full-text search   | For LIKE-heavy workloads, use **Elasticsearch** or PostgreSQL full-text search |

### API
| Concern            | Recommendation                                                         |
|--------------------|------------------------------------------------------------------------|
| Security           | Add **Spring Security** with JWT/OAuth2 for authentication             |
| Rate limiting      | Use **Spring Cloud Gateway** or API Gateway for throttling             |
| API versioning     | URL versioning (`/api/v1/`, `/api/v2/`) is already in place           |
| HTTPS              | Terminate SSL at load balancer or configure `server.ssl.*` properties  |

### Observability
| Concern            | Recommendation                                                         |
|--------------------|------------------------------------------------------------------------|
| Metrics            | Add **Spring Boot Actuator** + **Micrometer** → Prometheus/Grafana     |
| Distributed tracing| **Spring Cloud Sleuth** / **Micrometer Tracing** + Zipkin/Jaeger      |
| Centralized logs   | Ship logs to **ELK Stack** (Elasticsearch + Logstash + Kibana) or Datadog |

### Deployment
| Concern            | Recommendation                                                         |
|--------------------|------------------------------------------------------------------------|
| Containerization   | Create a `Dockerfile`; build with `mvn spring-boot:build-image`        |
| Orchestration      | Deploy to **Kubernetes**; use `Deployment`, `Service`, `ConfigMap`     |
| Config management  | Externalize secrets via **Spring Cloud Config** or Kubernetes Secrets  |
| CI/CD              | GitHub Actions / GitLab CI pipeline: build → test → Docker push → deploy |

### Example: Production `application.properties` overrides

```properties
# PostgreSQL
spring.datasource.url=jdbc:postgresql://db-host:5432/productdb
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=validate

# Connection pool
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5

# Cache (Redis)
spring.cache.type=redis
spring.data.redis.host=${REDIS_HOST}
spring.data.redis.port=6379

# Disable H2 console in production
spring.h2.console.enabled=false
```
