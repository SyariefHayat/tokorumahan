# Contributing Guide

Thank you for helping develop the Home Store Management System. This guide explains how to propose changes that follow the project's requirements, API contract, and architecture.

---

## Table of Contents

- [Before You Start](#before-you-start)
- [Development Workflow](#development-workflow)
- [Project Guidelines](#project-guidelines)
- [Checks Before Opening a Pull Request](#checks-before-opening-a-pull-request)
- [Commit Messages](#commit-messages)
- [Pull Requests](#pull-requests)
- [Security](#security)

---

## Before You Start

- Check the prerequisites and local setup in [README.md](README.md).
- Read the [Constitution](specs/00-constitution.md), [ARCHITECTURE.md](ARCHITECTURE.md), and the feature specification related to your change.
- For API changes, read the contract at `contracts/openapi.yaml`.
- Keep each pull request focused on one specification or one logical change. If requirements are ambiguous or conflict, ask for clarification before choosing behavior.

## Development Workflow

1. Create a branch from `main` with a short, descriptive name.
2. Update `contracts/openapi.yaml` first when changing an API endpoint, request, response, or schema.
3. Regenerate code affected by the contract:
   - Backend interfaces: from `apps/api`, run `./mvnw -B generate-sources`.
   - Frontend client and schemas: from the repository root, run `pnpm --dir apps/web gen:api`.
4. Never edit generated code by hand. Include checked-in frontend generated files when a contract change updates them.
5. Add a new Flyway migration for database schema changes. Do not modify migrations already applied to shared environments.
6. Implement only behavior within the approved scope and add or update related tests.
7. Run relevant checks and include the actual results in your pull request.

## Project Guidelines

- **Backend:** Java and Spring Boot modular monolith. Keep dependencies directed inward: `infrastructure/adapters → application → domain`. Cross-module access goes through public module APIs.
- **Frontend:** React and TypeScript. Avoid `any`. Use generated Orval/Zod code for endpoints already defined in OpenAPI; do not add a separate manual fetch or duplicate API type.
- Tests for requirements must identify their `REQ-ID`. See CON-15 in the Constitution.
- Follow the Constitution for transaction integrity, audit history, idempotency, authorization, time and currency handling, and sensitive data.
- Do not add features, dependencies, or architectural patterns outside the approved specification.

## Checks Before Opening a Pull Request

Run the relevant frontend checks from the repository root:

```sh
pnpm --dir apps/web gen:api
pnpm --dir apps/web lint
pnpm --dir apps/web typecheck
pnpm --dir apps/web test
pnpm --dir apps/web build
```

Check that generated frontend output is in sync with the contract:

```sh
git status --porcelain apps/web/src/shared/api/generated
```

Run backend verification from `apps/api`. Docker must be running because integration tests use Testcontainers:

```sh
cd apps/api
./mvnw -B verify
```

For contract linting, install root development dependencies and run:

```sh
pnpm install --frozen-lockfile
pnpm exec spectral lint contracts/openapi.yaml
```

Do not report a check as passing unless it was actually run.

## Commit Messages

Use Conventional Commits with one logical change per commit and a header no longer than 72 characters. A scope is optional; when present, it must be allowed by `commitlint.config.mjs`.

Examples:

```text
feat(sales): add checkout validation
fix(api): handle duplicate client uuid
docs(repo): clarify local Docker setup
```

Local Husky hooks run `lint-staged` before a commit and Commitlint for commit messages. Before a push, the hook runs Oxlint, TypeScript typecheck, and a backend compile without tests. GitHub Actions runs the full frontend tests and build plus backend verification.

## Pull Requests

Include:

- A concise summary and the reason for the change.
- Related requirements or `REQ-IDs`, when applicable.
- Checks actually run and their results.
- API contract and migration notes, when applicable.
- Screenshots or a short recording for visible UI changes.

CI checks contract linting, backend verification, frontend lint/typecheck/tests/build, generated client consistency, and commit messages.

## Security

- Never commit `.env` files, credentials, tokens, PINs, or private keys.
- Keep example environment files free of real secrets.
- Do not log PINs or authentication tokens.
- Do not include real customer or business data in tests, screenshots, or pull request discussions.
