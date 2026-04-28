# Chunkflow

This repository contains a lightweight split-stack setup:

- `frontend`: React app powered by Vite
- `backend`: Spring Boot REST API

## Frontend

```bash
cd frontend
npm install
npm run dev
```

## Backend

```bash
cd backend
mvn spring-boot:run
```

## Docker Dev

```bash
docker compose -f docker-compose.dev.yml up --build
```

Frontend: `http://localhost:5173`
Backend: `http://localhost:8080`

## Docker Production

```bash
docker compose -f docker-compose.prod.yml up --build
```

Frontend: `http://localhost:4173`
Backend: `http://localhost:8080`
