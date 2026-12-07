# AI-Assisted Development Documentation

## 1. Where & How AI Was Used
AI coding assistants / LLMs were used as a pair-programming tool across the development lifecycle:
* **Project Scaffolding:** Generating initial configuration templates for `docker-compose.yaml`, `application.yml`, and Flyway DDL scripts.
* **Dynamic Query Construction:** Drafting the JPA Criteria API predicates inside `CandidateSpecification` for combining optional keyword search, range filters, and skill joins.
* **Boilerplate & Error Handling:** Structuring Java Record DTOs, validation annotations, and RFC 7807 `ProblemDetail` handlers in `GlobalExceptionHandler`.
* **Test Generation:** Creating baseline unit test scenarios (`Mockito`) and end-to-end `MockMvc` integration test flows.

---

## 2. How AI Output Was Validated
Every piece of AI-generated code was verified through multiple checks:
* **Schema Verification:** Ran the application with `spring.jpa.hibernate.ddl-auto=validate` against a live PostgreSQL 16 Docker container to confirm JPA mappings matched Flyway SQL migrations.
* **Manual API Verification:** Tested all CRUD, validation error, duplicate conflict, and multi-criteria filter scenarios interactively via Swagger UI (`/swagger-ui.html`).
* **Automated Test Execution:** Executed `./mvnw test` to verify unit and integration test suites pass reliably.

---

## 3. Changes Made & AI Recommendations Overruled
* **Database Port Adjustment:** Initial Docker configuration mapped PostgreSQL to host port `5432`, which conflicted with a local PostgreSQL service on the host machine. Updated `docker-compose.yaml` and `application.yml` to map host port `5433` cleanly.
* **Spring Boot 4 Test Compatibility:** AI initially suggested Spring Boot 3 test annotations (`org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc`). Updated dependencies to `spring-boot-starter-webmvc-test` and migrated imports to Spring Boot 4's modular package structure (`org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`).
* **Overruled `FetchType.EAGER` on Skills Collection:** Avoided eager fetching on `Candidate.skills` to prevent N+1 query issues on list endpoints, keeping `FetchType.LAZY` and adding `query.distinct(true)` inside `CandidateSpecification` to prevent duplicate rows when joining `candidate_skills`.
* **Soft Delete vs. Hard Delete:** Chose soft-deletion (`deleted` flag + `@SQLRestriction`) rather than physical `DELETE` statements to preserve recruitment audit trails.
