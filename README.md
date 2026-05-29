# AeroRecon AI

AeroRecon AI is a demo-oriented airline travel payment reconciliation assistant.

The first implementation slice focuses on a safe business loop:

```text
demo data import -> deterministic reconciliation -> discrepancy tickets -> AI explanation placeholder -> human handling -> audit log
```

## Tech Stack

- Backend: Java 21, Spring Boot 3, PostgreSQL, Flyway, JdbcTemplate
- Frontend: Vue 3, TypeScript, Vite, Element Plus
- Database: PostgreSQL with a pgvector-ready Docker image

## Run Locally

Start PostgreSQL:

```bash
docker compose up -d db
```

Run backend:

```bash
cd backend
mvn spring-boot:run
```

Run frontend:

```bash
cd frontend
npm install
npm run dev
```

Then open:

```text
http://localhost:5173
```

## Current Slice

Implemented in this first slice:

- PostgreSQL schema through Flyway
- Demo dataset import endpoint
- Reconciliation batch creation and execution
- P0 deterministic rules:
  - amount mismatch
  - duplicate payment
  - unmatched refund
- Discrepancy list and detail APIs
- AI analysis placeholder with structured output shape
- Audit log writes for key actions
- Vue admin-style frontend shell

## Useful Endpoints

```text
POST /api/import/demo-dataset
POST /api/reconcile/batches
POST /api/reconcile/batches/{batchNo}/run
GET  /api/discrepancies
GET  /api/discrepancies/{discrepancyNo}
POST /api/discrepancies/{discrepancyNo}/ai-analysis
POST /api/discrepancies/{discrepancyNo}/actions
GET  /api/dashboard/summary
```
