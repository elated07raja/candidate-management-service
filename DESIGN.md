# Technical & Architectural Design Document

## 1. Architecture Overview
The application follows a clean **Layered Architecture** separating HTTP transport, business logic, and data persistence:
* **Controller Layer (`CandidateController`):** Handles REST routing, request deserialization, pagination (`Pageable`), and Bean Validation (`@Valid`).
* **DTO Layer (`CandidateRequest`, `CandidateResponse`):** Uses immutable **Java Records** to decouple the external API contract from internal JPA entities, preventing over-posting and `LazyInitializationException`.
* **Service Layer (`CandidateService`):** Encapsulates business rules (e.g., case-insensitive email uniqueness checks, experience range validation) and transactional boundaries (`@Transactional(readOnly = true)` for reads).
* **Repository Layer (`CandidateRepository`, `CandidateSpecification`):** Uses Spring Data JPA and the Criteria API (`JpaSpecificationExecutor`) to compose dynamic SQL `WHERE` predicates for optional search and filter parameters.
* **Exception Handling (`GlobalExceptionHandler`):** Centralizes error mapping using `@RestControllerAdvice` and returns standardized **RFC 7807 `ProblemDetail`** payloads.

---

## 2. Data Modeling & Database Decisions
* **Schema Management:** Managed via **Flyway** (`V1__create_candidates_table.sql`) with `spring.jpa.hibernate.ddl-auto=validate` to ensure deterministic, version-controlled schema changes.
* **Normalization:** Core candidate attributes live in `candidates`, while multi-valued skills are normalized into `candidate_skills` (`@ElementCollection`) to support clean skill-based filtering without brittle comma-separated string parsing.
* **Indexing:** B-Tree indexes are defined on `status`, `years_of_experience`, `deleted`, and `candidate_skills(skill)` to optimize multi-criteria filter queries.
* **Soft Deletes:** Candidates are soft-deleted (`deleted = true`) and automatically excluded from queries via Hibernate's `@SQLRestriction("deleted = false")`, preserving auditability and preventing accidental data loss.

---

## 3. Scaling Strategy for High Volume & Concurrency
If the platform scales to **millions of candidates** and **thousands of concurrent recruiters**, the architecture would evolve as follows:

1. **Dedicated Search Engine (Elasticsearch / OpenSearch):**
    * SQL `LIKE '%keyword%'` queries trigger full table scans at scale. Candidate profiles and parsed resume text would be indexed asynchronously into **Elasticsearch/OpenSearch** for sub-second full-text search, fuzzy matching, and relevance scoring.
2. **Database Scaling (Read Replicas & Partitioning):**
    * Route read-heavy search/filter traffic to **PostgreSQL Read Replicas** while directing writes to the primary instance.
    * Partition the `candidates` table by `status` (active pipeline vs. archived/rejected) or creation date to keep active indexes small and hot in memory.
3. **Distributed Caching (Redis):**
    * Cache frequently accessed candidate profiles (`GET /candidates/{id}`) and popular dashboard filter counts in **Redis**, using cache-aside invalidation on updates/deletes.
4. **Asynchronous Event-Driven Processing (Kafka / RabbitMQ):**
    * Offload heavy operations—such as resume PDF parsing, bulk CSV candidate imports, and email notifications—to background workers via **Apache Kafka** or **RabbitMQ** so API latency stays low.
5. **Horizontal Application Scaling & Security:**
    * Keep the Spring Boot service completely stateless so multiple replicas can scale horizontally behind an API Gateway / Load Balancer (Kubernetes).
    * Add **OAuth2 / JWT authentication** with Role-Based Access Control (Admin, Recruiter, Hiring Manager), rate limiting, and distributed observability (**OpenTelemetry + Prometheus/Grafana**).
