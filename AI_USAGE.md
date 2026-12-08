# AI-Assisted Development Process

## 1. Where & How AI Was Used
I used an LLM assistant as an iterative pair-programming tool while building this project:
* **Initial Scaffolding:** Generated the baseline `docker-compose.yaml`, `application.yml`, Flyway `V1` DDL script, and package layout (`controller`, `service`, `repository`, `dto`, `exception`).
* **Query & Validation Boilerplate:** Drafted the initial `JpaSpecification` predicates for multi-criteria filtering, Java Record DTOs with Jakarta Bean Validation annotations, and JUnit 5 / `MockMvc` test templates.
* **Debugging & Edge-Case Analysis:** Used AI to troubleshoot Spring Boot 4 dependency/package changes and verify fixes for database constraint and HTTP error-handling bugs discovered during review.

---

## 2. How I Validated AI Output
I did not accept generated code at face value; every layer was verified against the running runtime and edge cases:
* **Schema & Startup Validation:** Configured `spring.jpa.hibernate.ddl-auto=validate` alongside Flyway migrations so Hibernate verified entity mappings against PostgreSQL on every startup.
* **Interactive Endpoint Testing:** Tested CRUD operations, invalid payloads, and multi-criteria filter combinations via Swagger UI (`/swagger-ui.html`).
* **Automated Regression Tests:** Built unit tests (`CandidateServiceTest`) and full-context HTTP integration tests (`CandidateControllerIntegrationTest`) executed via `./mvnw test` using an isolated H2 test profile.
* **Database & Migration Verification:** Automated tests (`./mvnw test`) run against an in-memory H2 profile (`ddl-auto=create-drop`, Flyway disabled) so the test suite executes quickly without requiring Docker. Because H2 does not exercise PostgreSQL-specific partial unique indexes, Flyway migrations (`V1` and `V2__partial_unique_email_index.sql`) and the soft-delete -> re-create email lifecycle were explicitly verified against PostgreSQL 16 via Docker Compose.


---

## 3. Real Issues Caught & Changes Made to AI Output
Reviewing and testing the initial AI-generated implementation uncovered several subtle production bugs that I fixed:

1. **Soft-Delete Unique Email Collision (`V2` Migration + `409` Mapping):**
    * *The Bug:* The initial AI-generated schema placed an unconditional `UNIQUE` constraint on `candidates.email`, while the entity used `@SQLRestriction("deleted = false")`. Because repository duplicate checks ignored soft-deleted rows, deleting a candidate and re-creating a profile with the same email passed the service check and crashed with a `500` `DataIntegrityViolationException` at the database level.
    * *The Fix:* Added a `V2__partial_unique_email_index.sql` Flyway migration to drop the table-level unique constraint and create a case-insensitive partial unique index (`CREATE UNIQUE INDEX ... ON candidates (LOWER(email)) WHERE deleted = false`). Also mapped `DataIntegrityViolationException` to `409 Conflict` in `GlobalExceptionHandler` to handle concurrent duplicate `POST` requests safely.

2. **Catch-All Exception Handler Swallowing Spring MVC HTTP Errors (`404`/`405`/`415`/`400`):**
    * *The Bug:* The initial `GlobalExceptionHandler` defined `@ExceptionHandler(Exception.class)` without extending `ResponseEntityExceptionHandler`, causing unknown routes (`404`), unsupported HTTP methods (`405`), and unsupported media types (`415`) to be caught and returned as `500 Internal Server Error`. Invalid `?sort=` parameters (`PropertyReferenceException`) also fell into the `500` handler.
    * *The Fix:* Extended `ResponseEntityExceptionHandler` to preserve Spring's standard RFC 7807 `ProblemDetail` responses for `404`/`405`/`415`, explicitly mapped `PropertyReferenceException` to `400 Bad Request`, and added integration tests covering all four status codes.

3. **Test Suite Coupling to External Docker Database:**
    * *The Bug:* `CandidateManagerApplicationTests` lacked `@ActiveProfiles("test")`, meaning `./mvnw test` would fail for an evaluator if Docker was not running.
    * *The Fix:* Added `@ActiveProfiles("test")` so the entire test suite runs self-contained against in-memory H2.

4. **Spring Boot 4 Modular Test & Jackson 3 Adjustments:**
    * Updated AI-suggested Spring Boot 3 test imports to Spring Boot 4's modular `spring-boot-starter-webmvc-test` (`org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`) and instantiated `ObjectMapper` directly in integration tests where Jackson 3 is auto-configured.

---

## 4. AI Recommendations Rejected & Why
* **Hard Deletes (`repository.delete(entity)`):** Rejected physical deletion in favor of soft deletes (`deleted` boolean + `@SQLRestriction("deleted = false")`) so recruitment audit history is preserved while keeping active queries clean.
* **Eager Fetching on Skills (`FetchType.EAGER`):** Rejected eager loading on `Candidate.skills` (`@ElementCollection`) to avoid N+1 query overhead on paginated list endpoints, keeping `FetchType.LAZY` and adding `query.distinct(true)` inside `CandidateSpecification` to prevent duplicate rows when joining `candidate_skills`.
* **Modifying `V1` Flyway Script In-Place:** Instead of editing `V1__create_candidates_table.sql` when fixing the email index, I created a separate `V2__partial_unique_email_index.sql` migration so existing environments upgrade cleanly without Flyway checksum mismatches.
