# Sree Selvan Industries — Business Management System

**Tagline:** Smart Steel Fabrication & Business Management  
**Company Address:** 324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.

An end-to-end, AI-assisted steel fabrication business management platform unifying public product discovery, conversational quotation specification intake, deterministic pricing (area-based & BOM material-based + weight-distance transport), manager approvals, inventory reservation, 8-stage workshop production tracking, GST billing, verified Razorpay/UPI & cash payments, and delivery tracking.

---

## Tech Stack

- **Frontend:** React 19, TypeScript, Vite, Tailwind CSS, Radix UI / shadcn/ui patterns, Framer Motion, Lucide React, Recharts, React Router, React Hook Form, Zod, TanStack Query, Axios
- **Backend:** Java 21, Spring Boot 3.4, Spring Security (JWT), Spring Data JPA, Hibernate, WebSocket (STOMP), Bean Validation, Maven, OpenAPI/Swagger
- **Database:** PostgreSQL 18 + Flyway Migrations (62 normalized relational tables)
- **Future Mobile Client:** Flutter + Dart sharing the identical `/api/v1/**` REST & `/ws` WebSocket API

---

## Documentation Index

- [System Architecture](docs/architecture/system-architecture.md)
- [Business Workflows](docs/workflows/business-workflows.md)
- [Database ER Diagram](database/documentation/er-diagram.md)
- [Database Schema Reference](database/documentation/schema-reference.md)
- [Database Design Guide](docs/database/database-design.md)
- [API Module Design](docs/api/api-module-design.md)
- [UI Design System](docs/setup/ui-design-system.md)
- [Development Setup Guide](docs/setup/development-setup.md)

---

## Quick Start (Phase 1 Foundation)

1. Copy `.env.example` to `.env` and set your PostgreSQL credentials.
2. Create the database `sree_selvan_industries` in PostgreSQL.
3. Start the backend (`cd backend; mvn spring-boot:run "-Dspring-boot.run.profiles=dev"`). Flyway automatically creates the schema (`V1`–`V10`).
4. Start the frontend (`cd frontend; npm install; npm run dev`).
5. Open `http://localhost:5173` (Web App) or `http://localhost:8080/swagger-ui.html` (OpenAPI Docs).
