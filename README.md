# LoanPro Code Challenge — E-Commerce Application

Enterprise-style e-commerce demo built with **Spring Boot 3**, **Java 17**, **H2**, and a vanilla **JavaScript** frontend.

## Example CSV

**Download date:** June 17, 2026

The challenge references a LoanPro-provided example CSV. That file was not publicly available at implementation time, so this repository includes a sample CSV that follows the required structure:

- `sample-data/products.csv`
- `src/main/resources/data/products.csv` (used for initial seed data)

Required columns:

| Column | Type |
|--------|------|
| name | string |
| sku | string |
| description | string |
| category | string/enum |
| price | decimal |
| stock | int |
| weight_kg | decimal |

## Features

- Product CRUD (REST API + UI)
- Product search by name, SKU, description, or category
- CSV product import (upsert by SKU)
- Simulated purchase flow with stock validation and fake payment approval
- H2 file-based database with startup seed data
- Dockerized deployment

## Tech Stack

| Layer | Choice |
|-------|--------|
| Backend | Spring Boot 3.4, Java 17 |
| Database | H2 (embedded, file-based) |
| Frontend | HTML, CSS, vanilla JavaScript |
| CSV parsing | OpenCSV |
| Container | Docker + Docker Compose |

## Architecture Decisions

### Backend: Spring Boot monolith
A single deployable service keeps the challenge scope focused while still demonstrating layered architecture (controller → service → repository → entity).

**Alternatives considered:** Microservices (overkill for this scope), Quarkus/Micronaut (less common in enterprise Java shops).

### Database: H2 file mode
H2 runs locally without external dependencies and persists data to disk. The H2 console is enabled for local development.

**Alternatives considered:** PostgreSQL (better for production, but adds infra), in-memory H2 (data lost on restart).

### Frontend: Vanilla JavaScript
No build step or framework keeps the UI easy to run and inspect. The SPA-style tabs call REST endpoints directly.

**Alternatives considered:** React/Vue (more structure, but heavier setup), Thymeleaf (server-rendered, less separation).

### CSV import: Upsert by SKU
Import updates existing products when SKU matches, otherwise creates new records. Invalid rows are skipped with row-level error messages.

### Purchase flow: Simulated payment
Orders are persisted with a generated payment reference and `APPROVED` status. Stock is decremented transactionally.

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/products` | List products (`?q=` for search) |
| GET | `/api/products/search?q=` | Search products |
| GET | `/api/products/{id}` | Get product |
| POST | `/api/products` | Create product |
| PUT | `/api/products/{id}` | Update product |
| DELETE | `/api/products/{id}` | Delete product |
| POST | `/api/products/import` | Import CSV (`multipart/form-data`, field: `file`) |
| POST | `/api/purchases` | Complete purchase |

## Run Locally

### Prerequisites
- Java 17
- Maven 3.9+ (or use included Maven Wrapper)

**Windows with multiple Java versions:** IntelliJ may run the app with JDK 17, but `mvn` in a terminal may still use Java 8. Use one of these:

```bat
mvnj17.cmd clean install
mvnj17.cmd test
```

Or set `JAVA_HOME` before every Maven command:

```bat
set JAVA_HOME=C:\Program Files\Java\jdk-17.0.18
mvn clean install
```

### Option 1: Maven Wrapper

```bash
cd ecommerce
./mvnw spring-boot:run
```

Windows:

```bat
cd ecommerce
mvnw.cmd spring-boot:run
```

Or use helper scripts:

```bash
./scripts/run-local.sh
```

```bat
scripts\run-local.bat
```

Open [http://localhost:8080](http://localhost:8080)

H2 console (local only): [http://localhost:8080/h2-console](http://localhost:8080/h2-console)
- JDBC URL: `jdbc:h2:file:./data/ecommerce`
- User: `sa`
- Password: *(empty)*

### Option 2: Docker

```bash
cd ecommerce
docker compose up --build
```

Or:

```bash
./scripts/run-docker.sh
```

App: [http://localhost:8080](http://localhost:8080)

## Project Structure

```
ecommerce/
├── src/main/java/com/gilatest/ecommerce/
│   ├── controller/     REST endpoints
│   ├── service/          Business logic
│   ├── repository/       JPA repositories
│   ├── model/            Entities and enums
│   ├── dto/              Request/response objects
│   └── config/           Web config and seed data
├── src/main/resources/
│   ├── static/           Frontend (HTML/CSS/JS)
│   └── data/products.csv Seed data
├── sample-data/          Example CSV for import testing
├── scripts/              Run helpers
├── Dockerfile
└── docker-compose.yml
```

## GitHub Repository

Push this project to GitHub:

```bash
git init
git add .
git commit -m "Initial e-commerce challenge implementation"
git branch -M main
git remote add origin <your-repo-url>
git push -u origin main
```

## Notes

- Categories: `ELECTRONICS`, `CLOTHING`, `HOME`, `SPORTS`, `BOOKS`, `FOOD`, `OTHER`
- Seed data loads only when the database is empty
- CSV import accepts the same column structure as the sample file
