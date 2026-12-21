# Sree Selvan Industries — Development Environment Setup Guide

## 1. Required Prerequisites

- **Java Development Kit:** Eclipse Temurin JDK 21+ (`JAVA_HOME` configured)
- **Build Tool:** Apache Maven 3.9+ (`mvn -v`)
- **Database:** PostgreSQL 16+ / 18+ running on port `5432`
- **Node.js & npm:** Node.js 20+ / 24+ and npm 10+
- **Optional (Containerized Dev/Prod):** Docker Desktop + Docker Compose v2

---

## 2. Environment Configuration

Copy `.env.example` to `.env` in the repository root and update database credentials and integration keys:

```powershell
Copy-Item .env.example .env
```

Key Phase 1 variables:
- `DB_HOST=localhost`
- `DB_PORT=5432`
- `DB_NAME=sree_selvan_industries`
- `DB_USERNAME=postgres`
- `DB_PASSWORD=<your_postgres_password>`
- `JWT_SECRET=<at-least-64-char-random-secret>`
- `CORS_ALLOWED_ORIGINS=http://localhost:5173,http://localhost:3000`

---

## 3. PostgreSQL Setup

Create the application database in PostgreSQL:

```sql
CREATE DATABASE sree_selvan_industries;
```

Flyway automatically runs all versioned SQL migrations located in `backend/src/main/resources/db/migration/` on backend startup.

---

## 4. Running Backend (Spring Boot)

```powershell
cd backend
$env:DB_PASSWORD="<your_postgres_password>"
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Verify:
- Health API: `http://localhost:8080/api/v1/system/health`
- Public Company API: `http://localhost:8080/api/v1/system/public-info`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

Run Backend Tests:
```powershell
cd backend
mvn test
```

---

## 5. Running Frontend (React + Vite)

```powershell
cd frontend
npm install
npm run dev
```

Verify:
- Web Application: `http://localhost:5173`

Run Frontend Tests & Build:
```powershell
cd frontend
npm test
npm run build
```

---

## 6. Docker Compose (Full Stack)

```powershell
docker compose up --build
```
- Frontend via Nginx: `http://localhost:3000`
- Backend API: `http://localhost:8080`
- PostgreSQL: `localhost:5432`
