# Enterprise Microservices Reference Project

A serious **interview-reference** microservices platform built with **Java 17, Spring Boot 3.5.x, Spring Cloud 2025.0.x, Spring Security, Spring Data JPA, Eureka, Config Server, Gateway, Feign, Resilience4j, Kafka, Redis, LocalStack (S3 + SQS), Docker Compose** and a realistic service breakdown.

> This repository is intentionally designed to help you answer senior/lead-level interview questions across Java, Spring Boot, Spring Cloud, JPA, security, messaging, AWS integration, resilience, Docker Compose, and distributed-system design.

---

## 1. What is inside this project?

### Service Landscape

| Service              | Port | Responsibility                                      | Key Interview Topics                                      |
| -------------------- | ---: | --------------------------------------------------- | --------------------------------------------------------- |
| discovery-server     | 8761 | Eureka registry                                     | service discovery, client-side load balancing             |
| config-server        | 8888 | centralized configuration                           | externalized config, native config repo, config client    |
| api-gateway          | 8080 | entry point, JWT validation, routing, rate limiting | gateway, filters, JWT propagation, Redis rate limiter     |
| auth-service         | 8091 | registration + login + JWT issuing                  | Spring Security, BCrypt, stateless auth, user roles       |
| customer-service     | 8092 | customer profile management                         | CRUD, JPA, Flyway, controller/service/repository layering |
| catalog-service      | 8093 | product catalog                                     | JPA, MySQL, schema init, product APIs                     |
| inventory-service    | 8094 | stock reservation/release                           | optimistic locking, transactional updates, internal APIs  |
| order-service        | 8095 | order orchestration + outbox + Kafka publish        | saga thinking, outbox pattern, Feign, Resilience4j        |
| notification-service | 8096 | Kafka consumer + S3 archive + SQS forwarding        | async processing, LocalStack, AWS integration             |

---

## 2. Architecture at a glance

```mermaid
flowchart LR
    Client --> Gateway
    Gateway --> Auth
    Gateway --> Customer
    Gateway --> Catalog
    Gateway --> Inventory
    Gateway --> Order

    Gateway -. service discovery .-> Eureka
    Auth -. registers .-> Eureka
    Customer -. registers .-> Eureka
    Catalog -. registers .-> Eureka
    Inventory -. registers .-> Eureka
    Order -. registers .-> Eureka
    Notification -. registers .-> Eureka

    Gateway -. config .-> Config
    Auth -. config .-> Config
    Customer -. config .-> Config
    Catalog -. config .-> Config
    Inventory -. config .-> Config
    Order -. config .-> Config
    Notification -. config .-> Config

    Order --> Inventory
    Order --> Kafka[(Kafka)]
    Notification --> Kafka
    Notification --> LocalStack[(LocalStack S3/SQS)]
    Auth --> Postgres[(PostgreSQL)]
    Customer --> Postgres
    Inventory --> Postgres
    Order --> Postgres
    Catalog --> MySQL[(MySQL)]
    Gateway --> Redis[(Redis)]
```

---

## 3. Interview-ready design decisions & Questions

### Why gateway validates JWT?

It lets cross-cutting security happen at the edge:

- reject bad tokens early
- enrich downstream requests with `X-User-Id`, `X-User-Email`, `X-User-Roles`
- keep business services simpler for the demo

> In a production environment, you would still consider resource-server validation inside each service or mTLS between services.

### Why Eureka?

For interviews, Eureka is still useful to explain:

- registration/discovery
- service instances
- client-side load balancing
- loose coupling between caller and callee

### Why Config Server?

It demonstrates:

- external configuration
- service-specific YAML
- environment overrides
- separation of code and runtime config

### Why the outbox pattern in order-service?

Because in distributed systems, **saving DB data and publishing Kafka messages in the same logical business action** needs reliability.  
This project stores an `order_outbox_events` record in the same DB transaction as the order, then a scheduler publishes pending events.

### Why Kafka + notification-service?

To show:

- asynchronous communication
- eventual consistency
- event-driven architecture
- decoupling order creation from side effects

### Why LocalStack?

To demonstrate AWS integration locally:

- S3 archive
- SQS handoff
- local development without real cloud cost

---

## 4. Core folder structure

```text
enterprise-microservices-reference/
├── pom.xml
├── docker-compose.yml
├── README.md
├── infrastructure/
│   ├── postgres/init
│   ├── mysql/init
│   └── localstack/init
├── shared-platform/
├── discovery-server/
├── config-server/
├── api-gateway/
├── auth-service/
├── customer-service/
├── catalog-service/
├── inventory-service/
├── order-service/
└── notification-service/
```

---

## 5. Tech stack

- **Java 17**
- **Spring Boot 3.5.x**
- **Spring Cloud 2025.0.x**
- **Spring Cloud Gateway (WebFlux server)**
- **Spring Cloud Netflix Eureka**
- **Spring Cloud Config**
- **Spring Data JPA**
- **Flyway**
- **Spring Security**
- **JWT (jjwt)**
- **OpenFeign**
- **Resilience4j**
- **Spring for Apache Kafka**
- **Redis**
- **PostgreSQL**
- **MySQL**
- **Spring Cloud AWS / AWSpring**
- **LocalStack**
- **Docker Compose**

---

## 6. How to run

### Step 1: keep a strong JWT secret

Update the `JWT_SECRET` in `docker-compose.yml` to a long value.

### Step 2: build and run

```bash
docker compose up -d --build
```

### Step 3: open important URLs

- Eureka: `http://localhost:8761`
- Config Server: `http://localhost:8888`
- Gateway: `http://localhost:8080`

---

## 7. Demo flow

### Register user

```bash
curl -X POST http://localhost:8080/api/auth/register   -H "Content-Type: application/json"   -d '{
    "email":"kiran@example.com",
    "fullName":"Kiran Sai",
    "password":"Secret@123"
  }'
```

### Login

```bash
curl -X POST http://localhost:8080/api/auth/login   -H "Content-Type: application/json"   -d '{
    "email":"kiran@example.com",
    "password":"Secret@123"
  }'
```

Copy the `accessToken`.

### Create customer profile

```bash
curl -X PUT http://localhost:8080/api/customers/profile   -H "Authorization: Bearer <TOKEN>"   -H "Content-Type: application/json"   -d '{
    "authUserId":2,
    "email":"kiran@example.com",
    "fullName":"Kiran Sai",
    "phone":"+91-9000000000"
  }'
```

### Create catalog product

```bash
curl -X POST http://localhost:8080/api/catalog/products   -H "Authorization: Bearer <TOKEN>"   -H "Content-Type: application/json"   -d '{
    "sku":"BOOK-ARCH-002",
    "name":"Microservices Architecture Notes",
    "description":"Interview reference product",
    "price":799
  }'
```

### Create order

```bash
curl -X POST http://localhost:8080/api/orders   -H "Authorization: Bearer <TOKEN>"   -H "Content-Type: application/json"   -d '{
    "customerId":2,
    "customerEmail":"kiran@example.com",
    "items":[
      {
        "sku":"BOOK-ARCH-001",
        "quantity":1,
        "unitPrice":499
      }
    ]
  }'
```

Result:

1. order saved in PostgreSQL
2. inventory reserved through Feign call
3. outbox record inserted
4. scheduler publishes `orders.created` to Kafka
5. notification-service consumes event
6. event archived to LocalStack S3
7. message sent to LocalStack SQS

---

## 8. Key interview questions this project helps you answer

### Java / Spring Boot

- Difference between `@Component`, `@Service`, `@Repository`, `@RestController`
- Why constructor injection is preferred
- How `@Transactional` should be placed in service layer
- Why Flyway is useful
- Why DTOs are better than exposing entities directly

### Spring Security / JWT

- How stateless auth works
- Why BCrypt is used for password storage
- How JWT is generated and validated
- Difference between authentication and authorization
- Why gateway validation is useful

### Spring Cloud

- How Config Server helps
- What Eureka solves
- What gateway does in microservices
- Difference between service discovery and API gateway

### JPA / Database

- Entity lifecycle
- why `@Version` helps with optimistic locking
- why one service should own one database
- how Flyway gives versioned schema evolution
- how you avoid lazy-loading issues in APIs

### Microservices / Distributed Systems

- sync vs async calls
- why network calls fail and need retries/circuit breakers
- what eventual consistency means
- what the outbox pattern solves
- how to design compensating transactions in a saga

### Messaging / Kafka

- why Kafka is used for decoupling
- producer/consumer basics
- topic-based integration
- idempotency concerns
- retry/DLQ strategy (good next enhancement)

### AWS / Cloud

- local development with LocalStack
- S3 archival use case
- SQS queue handoff
- how this maps to real AWS deployment
- how you would replace LocalStack with managed AWS services in production

### DevOps / Docker Compose

- multi-service startup
- infra as code for local dev
- per-service Dockerfile
- environment variables for runtime config
- readiness / health endpoint thinking

---

## 9. Production enhancements you can mention in interviews

This project is intentionally reference-focused. In a real production platform, I would add:

- OAuth2 / OIDC or Keycloak instead of only custom JWT auth service
- distributed tracing with OpenTelemetry + Tempo/Jaeger
- Prometheus + Grafana dashboards
- centralized logs via ELK / OpenSearch
- DLQ + retry topics for Kafka
- schema registry + Avro / Protobuf for stronger event contracts
- Testcontainers-based integration tests
- contract tests between services
- Kubernetes manifests / Helm charts
- blue-green or canary deployment workflow
- secret management with AWS Secrets Manager or Vault
- mTLS or zero-trust networking between services
- idempotency keys on order creation
- API versioning and formal error catalog

---

## 10. AWS mapping for interview discussion

| Local in this project     | Real AWS equivalent                                        |
| ------------------------- | ---------------------------------------------------------- |
| LocalStack S3             | Amazon S3                                                  |
| LocalStack SQS            | Amazon SQS                                                 |
| Docker Compose Kafka      | Amazon MSK or self-managed Kafka                           |
| Docker Compose PostgreSQL | Amazon RDS PostgreSQL                                      |
| Docker Compose MySQL      | Amazon RDS MySQL                                           |
| Redis container           | Amazon ElastiCache Redis                                   |
| Config files              | AWS AppConfig / Parameter Store / Git-backed Config Server |
| Docker host               | ECS / EKS / EC2                                            |

---

## 11. Suggested storytelling in interview

Use this flow:

1. **At a high level**  
   “I designed the system as a distributed commerce-style reference platform with gateway, config, discovery, security, domain services, async messaging and AWS integration.”

2. **Internally**  
   “Gateway validates JWT, routes requests, and rate-limits. Order-service uses Feign + Resilience4j to reserve stock, persists orders with an outbox row in the same DB transaction, and a scheduled publisher emits Kafka events. Notification-service consumes those events and archives them to S3 plus forwards them to SQS.”

3. **Trade-offs**  
   “For interview clarity, I kept the security model centralized at the gateway, but in production I would also consider per-service resource server validation or mTLS.”

4. **Production evolution**  
   “The next steps would be tracing, dashboards, DLQs, stronger contracts, Kubernetes, and full CI/CD.”

---

## 12. Important note about verification

This repository is created in an offline environment, so dependency resolution and full runtime verification were not performed here.  
The structure, configuration, and code are intentionally written in a **real-world style** so you can study, extend, and run it in a normal development environment with internet access.

---

## 13. Fast recap

If a senior interviewer asks what this project demonstrates, say:

> “It covers secure microservices with gateway + JWT, centralized config, Eureka discovery, transactional JPA services, Feign-based service calls, resilience patterns, Kafka-driven asynchronous processing, outbox reliability, Redis rate limiting, and AWS-style integrations through S3/SQS using LocalStack — all orchestrated through Docker Compose.”
