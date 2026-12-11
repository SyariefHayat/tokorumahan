# Home Store Management System

A point-of-sale and store operations system for family-owned stores. The project uses a modular monolith backend, an OpenAPI-first API contract, and a React web application designed for offline-capable workflows. It is under active development and is not production-ready.

---

## Table of Contents

- [Home Store Management System](#home-store-management-system)
  - [Table of Contents](#table-of-contents)
  - [About](#about)
  - [Features](#features)
  - [Tech Stack](#tech-stack)
  - [Architecture](#architecture)
  - [Project Structure](#project-structure)
  - [Getting Started](#getting-started)
  - [Configuration](#configuration)
  - [Security](#security)
  - [How to Contribute](#how-to-contribute)
  - [What's Next](#whats-next)
  - [License](#license)
  - [Acknowledgements](#acknowledgements)
  - [Author](#author)

---

## About

This project aims to provide a POS and operations system for family-owned stores. It is designed around an API-first contract and a modular monolith so business capabilities can be developed as separate modules while running as one backend application.

## Features

**Available foundations**

- OpenAPI contract split into an entry point, endpoint paths, and schemas.
- Generated Spring interfaces, Orval API clients, and Zod schemas.
- React web application with a local Docker Compose development stack.
- PostgreSQL schema changes managed through Flyway.

**Planned product areas** — these describe the product scope; they do not mean every workflow is implemented:

- User identity, roles, and business units.
- Product catalog, purchasing, stock batches, and inventory movements.
- Sales, customer receivables, cash and expenses, and daily operations.
- Reporting, audit logs, notifications, settings, and offline synchronization.

## Tech Stack

| Area                             | Technology                                 |
| -------------------------------- | ------------------------------------------ |
| Frontend                         | React, TypeScript, Vite, Oxlint, Vitest    |
| API                              | Java 21, Spring Boot, Spring Modulith      |
| Database and migrations          | PostgreSQL, Spring Data JPA, Flyway        |
| API contract and code generation | OpenAPI 3.1, OpenAPI Generator, Orval, Zod |
| Local development                | Docker Compose, pnpm                       |
| Docker deployment proxy          | Caddy                                      |

## Architecture

The backend is a modular monolith. The OpenAPI contract is the source of truth for API shapes; generated code is consumed by the frontend and backend. Flyway owns database schema changes. The frontend uses Vite for local development.

The root `docker-compose.yml` has two profiles:

- `development` runs local PostgreSQL, the API, and Vite.
- `production` builds the API and SPA, then uses Caddy to serve the SPA, proxy `/api/v1/*` to the API, and provide HTTPS for a public domain.

The production profile is a deployment template. The application is not production-ready until application authentication and production security configuration are complete. See [ADR-0012](specs/adr/0012-caddy-reverse-proxy.md) for the Caddy decision.

## Project Structure

```text
.
├── .github/
│   └── workflows/       CI workflows
├── apps/
│   ├── api/             Java + Spring Boot backend
│   │   └── src/
│   └── web/             React + Vite frontend
│       └── src/
├── contracts/
│   ├── openapi.yaml     OpenAPI entry point
│   ├── paths/           Endpoint definitions by area
│   └── schemas/         Shared and domain schemas
├── infra/
│   └── caddy/           Caddy configuration
├── specs/
│   ├── adr/             Architecture Decision Records
│   ├── requirements/   Requirements and traceability
│   └── 00-constitution.md
├── .env.example
├── CONTRIBUTING.md
├── docker-compose.yml   Development and production profiles
└── README.md
```

Generated API files live under `apps/api/target/generated-sources` and `apps/web/src/shared/api/generated`. Regenerate them from the contract; do not edit them by hand.

## Getting Started

**Prerequisites:** Docker with Docker Compose v2. To run checks directly on the host, use Node.js 22, pnpm 12.29.0, and JDK 21.

From the repository root, start the development stack:

```sh
cp .env.example .env
docker compose --profile development up --build -d
docker compose --profile development ps
```

Local services:

| Service         | Address                 |
| --------------- | ----------------------- |
| Web application | <http://localhost:5174> |
| API             | <http://localhost:8080> |
| PostgreSQL      | `localhost:5433`        |

Ports 5174 and 5433 are the defaults so this stack can run alongside District 13. Change `WEB_PORT` or `POSTGRES_PORT` in `.env` if needed.

Useful commands:

```sh
docker compose --profile development logs -f api
docker compose --profile development logs -f web
docker compose --profile development down
```

The `down` command keeps database data. To delete the local database volume and its data, run `docker compose --profile development down -v`.

Run frontend checks on the host:

```sh
pnpm --dir apps/web install --frozen-lockfile
pnpm --dir apps/web gen:api
pnpm --dir apps/web lint
pnpm --dir apps/web typecheck
pnpm --dir apps/web test
pnpm --dir apps/web build
```

Run backend verification from the API directory. Docker must be running because integration tests use Testcontainers:

```sh
cd apps/api
./mvnw -B verify
```

## Configuration

`.env.example` contains local development defaults and placeholders for the production profile. Local development values must not be reused in staging or production.

| Variable            | Purpose                                   |
| ------------------- | ----------------------------------------- |
| `POSTGRES_DB`       | Local development database name           |
| `POSTGRES_USER`     | Local development database user           |
| `POSTGRES_PASSWORD` | Local development database password       |
| `POSTGRES_PORT`     | Host port for local PostgreSQL            |
| `API_PORT`          | Host port for the development API         |
| `WEB_PORT`          | Host port for the Vite development server |
| `DB_URL`            | Production PostgreSQL JDBC URL            |
| `DB_USER`           | Production database user                  |
| `DB_PASSWORD`       | Production database password              |
| `SITE_ADDRESS`      | Public domain served by Caddy             |

To start the Docker production profile, copy `.env.example` to `.env.production`, set the production database connection and `SITE_ADDRESS`, and point that domain to the Docker host. Ensure inbound ports 80 and 443 are available, then run:

```sh
docker compose --env-file .env.production --profile production up --build -d
```

Stop it with:

```sh
docker compose --env-file .env.production --profile production down
```

## Security

- Compose development credentials are for local use only. Do not reuse them in staging or production.
- Do not commit `.env` files, credentials, PINs, access tokens, or private keys.
- Do not write PINs or authentication tokens to logs.
- Do not expose the development stack or production template publicly until application authentication and production security configuration are complete.

## How to Contribute

Read [CONTRIBUTING.md](CONTRIBUTING.md) for the branch, code generation, checks, commit, and pull request workflow. Before changing behavior, read the applicable specifications in `specs/`, the [Constitution](specs/00-constitution.md), and [ARCHITECTURE.md](ARCHITECTURE.md).

## What's Next

Development follows the requirements and architecture roadmap: implement the business modules, complete contract-backed API and frontend workflows, build and verify offline synchronization, expand requirement-linked tests, and finalize production deployment decisions.

## License

No license has been specified in this repository yet. Please contact the project owner before redistributing or reusing the project.

## Acknowledgements

Thanks to the open-source communities behind Spring, React, Vite, PostgreSQL, OpenAPI, Orval, Zod, and the other tools used by this project.

## Author

**Project:** Home Store Management System

**Author / maintainer:** Not listed publicly yet.
