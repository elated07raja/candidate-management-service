# Candidate Management System

A RESTful backend application built with **Java 21**, **Spring Boot 4**, **Spring Data JPA**, and **PostgreSQL** to manage, search, and filter recruitment candidates.

---

## Prerequisites

* **Java 21+** (Tested with Java 21)
* **Docker & Docker Compose** (for running PostgreSQL)
* **Maven** (or use the included `./mvnw` wrapper)

---

## Quick Start

### 1. Start the PostgreSQL Database
```bash
docker-compose up -d
```
*(Runs PostgreSQL 16 on `localhost:5433` with database `candidate_db`.)*

### 2. Run the Application
```bash
./mvnw spring-boot:run
```
Flyway automatically applies database migrations on startup. The server starts at **`http://localhost:8080`**.

### 3. Explore the API (Swagger UI)
Open **`http://localhost:8080/swagger-ui.html`** in your browser to inspect and test all endpoints interactively.

### 4. Run Automated Tests
```bash
./mvnw test
```
*(Runs unit tests with JUnit 5/Mockito and integration tests with MockMvc + H2 in PostgreSQL compatibility mode.)*

---

## API Endpoints Overview

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/v1/candidates` | Create a new candidate |
| `GET` | `/api/v1/candidates/{id}` | Retrieve candidate details by UUID |
| `PUT` | `/api/v1/candidates/{id}` | Update an existing candidate |
| `DELETE` | `/api/v1/candidates/{id}` | Soft-delete a candidate |
| `GET` | `/api/v1/candidates` | Search, filter, sort, and paginate candidates |

### Sample `curl` Commands

**Create a Candidate:**
```bash
curl -X POST http://localhost:8080/api/v1/candidates \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Alice",
    "lastName": "Smith",
    "email": "alice@example.com",
    "phone": "+15551112222",
    "currentRoleTitle": "Senior Java Engineer",
    "yearsOfExperience": 6,
    "status": "INTERVIEWING",
    "skills": ["Java", "Spring Boot", "PostgreSQL"]
  }'
```

**Multi-Criteria Search & Filter:**
```bash
curl "http://localhost:8080/api/v1/candidates?q=alice&status=INTERVIEWING&minExp=4&maxExp=10&skills=Java&page=0&size=10&sort=createdAt,desc"
```
