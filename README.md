> ## What is this template all about?
>
> A production-ready starter kit that comes with the routine checks already in place — CI build, commit-message and pull-request title validation, and automated dependency updates. It lets you start from working functionality rather than wiring the basics from scratch.

---

# Document Intelligence Catalog Service

GitHub template for the iQ Key Value platform. Extends the standard `foundation-microservice-project-layout` with a multi-tenant, JWT-secured catalog service backed by PostgreSQL, RabbitMQ, MinIO, and Ollama.

## What this service does

The Catalog Service is the venue library at the centre of the platform. Every venue an organization works with — its details, photos, floor plans and documents — lives here, along with the AI tooling that helps people find and understand it. It is multi-tenant: each organization sees only its own venues, alongside a platform-curated master catalog that everyone can read.

**A venue library per organization** — full create, read, update and delete over a tenant's own venue records. Reading (search, list, detail) is open to every member; editing is restricted to owners and admins. Every metadata edit is recorded as an append-only history, so you can see who changed a field, when, and whether the value came from a person or the import pipeline.

**Uploads that become venues** — photos and attachments go straight to private storage through presigned URLs and are attached to the owning venue. A separate venue-less upload accepts a brochure, spreadsheet or image and hands it to the processing worker, which derives the venue; the client polls the upload until the derived venue is linked.

**AI over your own venues** — semantic search understands a plain-language brief rather than exact keywords. A one-shot "ask" answers a question grounded in a single venue or a ranked shortlist and returns the source chunks it used, so the UI can show citations. Persistent chat sessions keep the conversation going. A "fill from source" assistant reads one field out of a document for review before it is applied. All of it degrades gracefully when the model is unavailable.

**The master catalog** — a platform-curated directory of venues: read-only for tenants and managed in full by platform administrators, who also get the curation fields and ingestion provenance that tenants never see. Administrators can act on any tenant's venues without being a member of that tenant.

**Notes and extracted text** — smart notes are sticky notes pinned to a venue, and text contents are the raw or markdown chunks extracted from source documents. Both are searchable and both are mirrored on the admin surface.

## Template Usage

1. Click **[Use this template](https://github.com/IQKV/docintelligence-catalog-service/generate)** to create your repository
2. Replace all `catalog` / `catalogservice` / `CatalogService` tokens with your service name (see the token map in `foundation-microservice-project-layout`)
3. Update `pom.xml` — `artifactId`, `name`, `description`, `start-class`
4. Rename the Java package from `com.iqkv.docintelligence.catalogservice` to your package
5. Rename `docker/postgres/init-catalog.sql` and update the `catalogservice` database and `svc_catalog_*` credentials to match
6. Adjust or extend the feature modules to fit your use case
7. Remove unused dependencies from `pom.xml` (e.g. `spring-ai-starter-model-ollama` if no LLM integration is needed)

## Quick Links

- [API Documentation](./docs/api/README.md)
- [Architecture Overview](./docs/architecture/README.md)
- [Deployment Guide](./docs/deployment/README.md)
- [Contributing Guidelines](.github/CONTRIBUTING.md)

## API

Base path: `/api/v1/catalog`

All endpoints require a valid RS256 Bearer token unless marked `public`. Tenant-scoped paths resolve tenant context from the `X-Tenant-ID` header or the JWT `tenant_id` claim; `/admin/**` paths take the tenant from the `{tenantKey}` path variable.

**Auth legend:** `public` = no token · `MEMBER` / `TENANT_OWNER` / `ADMIN` = tenant authorities · `PLATFORM_ADMIN` = platform administrator

### Endpoint groups

| Group                                                                                 | Base path                                    | Auth                            |
| :------------------------------------------------------------------------------------ | :------------------------------------------- | :------------------------------ |
| [Ping](./docs/api/README.md#ping-reachability-probes)                                 | `/ping`                                      | mixed                           |
| [Master venues (tenant)](./docs/api/README.md#master-venues-tenant-surface)           | `/master-venues`                             | `MEMBER`                        |
| [Master venues (admin)](./docs/api/README.md#master-venues-admin-surface)             | `/admin/master-venues`                       | `PLATFORM_ADMIN`                |
| [Venues (tenant)](./docs/api/README.md#venues-tenant-surface)                         | `/venues`                                    | `MEMBER`/`TENANT_OWNER`/`ADMIN` |
| [Venues (write)](./docs/api/README.md#venues-write-surface--tenant-owner--admin)      | `/venues`                                    | `TENANT_OWNER`/`ADMIN`          |
| [Venue assets](./docs/api/README.md#venue-assets-tenant-surface)                      | `/venues/{venueId}/assets`                   | `TENANT_OWNER`/`MEMBER`         |
| [Venue asset import](./docs/api/README.md#venue-asset-import-tenant-surface)          | `/venue-assets`                              | `TENANT_OWNER`/`MEMBER`         |
| [Venue enrichment](./docs/api/README.md#venue-enrichment-tenant-surface)              | `/venues/{venueId}/enrichment`               | `TENANT_OWNER`/`MEMBER`         |
| [Venue ask](./docs/api/README.md#venue-ask-tenant-surface)                            | `/venues/ask`                                | `TENANT_OWNER`/`MEMBER`         |
| [Venue chat](./docs/api/README.md#venue-chat-tenant-surface)                          | `/chat`                                      | `TENANT_OWNER`/`MEMBER`         |
| [Venue text contents](./docs/api/README.md#venue-text-contents-tenant-surface)        | `/venue-text-contents`                       | `MEMBER`/`TENANT_OWNER`/`ADMIN` |
| [Venue smart notes](./docs/api/README.md#venue-smart-notes-tenant-surface)            | `/venue-smart-notes`                         | `MEMBER`/`TENANT_OWNER`/`ADMIN` |
| [Venues (admin)](./docs/api/README.md#venues-admin-surface)                           | `/admin/{tenantKey}/venues`                  | `PLATFORM_ADMIN`                |
| [Venue assets (admin)](./docs/api/README.md#venue-assets-admin-surface)               | `/admin/{tenantKey}/venues/{venueId}/assets` | `PLATFORM_ADMIN`                |
| [Venue asset import (admin)](./docs/api/README.md#venue-asset-import-admin-surface)   | `/admin/{tenantKey}/venue-assets`            | `PLATFORM_ADMIN`                |
| [Venue text contents (admin)](./docs/api/README.md#venue-text-contents-admin-surface) | `/admin/{tenantKey}/venue-text-contents`     | `PLATFORM_ADMIN`                |
| [Venue smart notes (admin)](./docs/api/README.md#venue-smart-notes-admin-surface)     | `/admin/{tenantKey}/venue-smart-notes`       | `PLATFORM_ADMIN`                |

Full endpoint tables with request/response details: [docs/api/README.md](./docs/api/README.md)

## Tech Stack

- Java 25 / Spring Boot (latest via parent POM)
- Spring AI Ollama starter (local LLM connectivity)
- MyBatis 3.x (no JPA) + PostgreSQL 17
- Liquibase for schema migrations
- RabbitMQ for async messaging
- Spring Security + OAuth2 Resource Server (RS256 JWT)
- MinIO client for S3-compatible object storage
- Micrometer + Prometheus
- springdoc-openapi (Swagger UI)

## Prerequisites

- JDK 25 (Eclipse Temurin)
- Maven 3.9+
- Node.js >= 22.15.0 & pnpm >= 10.33.2 (git hooks)
- Docker & Docker Compose
- [Ollama](https://ollama.com) running locally with at least one model pulled (e.g. `ollama pull llama3.2`)

## Quick Start

```bash
# Clone or use as template
git clone https://github.com/IQKV/docintelligence-catalog-service.git my-service
cd my-service

# Install git hooks
pnpm install

# Pull a model into Ollama (one-time)
ollama pull llama3.2

# Copy environment variables
cp .env.example .env.local
# Defaults point to Ollama on localhost:11434 — no API key needed for local dev

# Start dependencies (PostgreSQL, RabbitMQ, MinIO, etc.)
docker compose up -d

# Run the service
./mvnw spring-boot:run -Pdev
# → API:          http://localhost:8080
# → Actuator:     http://localhost:8081/actuator/health
# → Swagger:      http://localhost:8080/swagger-ui.html
# → MinIO:        http://localhost:9003 (console)
# → DbGate:       http://localhost:3100
```

## Environment Variables

| Variable                              | Default                  | Description                               |
| ------------------------------------- | ------------------------ | ----------------------------------------- |
| `DB_HOST`                             | `localhost`              | PostgreSQL host                           |
| `DB_PORT`                             | `5432`                   | PostgreSQL port                           |
| `DB_NAME`                             | `catalogservice`         | Database name                             |
| `DB_USERNAME`                         | `svc_catalog_dba`        | Database user                             |
| `DB_PASSWORD`                         | `svc_catalog_dba`        | Database password                         |
| `RABBITMQ_HOST`                       | `localhost`              | RabbitMQ host                             |
| `RABBITMQ_PORT`                       | `5672`                   | RabbitMQ AMQP port                        |
| `RABBITMQ_USERNAME`                   | `svc_catalog_rmq`        | RabbitMQ user                             |
| `RABBITMQ_PASSWORD`                   | `svc_catalog_rmq`        | RabbitMQ password                         |
| `OBJECTSTORAGE_ENDPOINT`              | `http://localhost:9000`  | S3-compatible endpoint (MinIO in SIT/UAT) |
| `OBJECTSTORAGE_PUBLIC_ENDPOINT`       | _(empty)_                | Public URL used to rewrite presigned URLs |
| `OBJECTSTORAGE_ACCESS_KEY`            | `iqkv`                   | S3 access key                             |
| `OBJECTSTORAGE_SECRET_KEY`            | `iqkv_password`          | S3 secret key                             |
| `OBJECTSTORAGE_BUCKET_NAME`           | `catalog-assets`         | Private bucket holding catalog assets     |
| `OBJECTSTORAGE_REGION`                | `us-east-1`              | S3 region                                 |
| `OBJECTSTORAGE_SSL`                   | `false`                  | Use HTTPS for the S3 endpoint             |
| `MESSAGING_ENABLED`                   | `false`                  | Maps to `iqkv.messaging.rabbitmq.enabled` |
| `SPRING_AI_OLLAMA_BASE_URL`           | `http://localhost:11434` | Ollama server URL                         |
| `SPRING_AI_OLLAMA_CHAT_OPTIONS_MODEL` | `llama3.2`               | Model name (must be pulled in Ollama)     |
| `ROLLOUT_MODE`                        | `MULTI_TENANT`           | Platform rollout mode                     |

> Copy `.env.example` to `.env.local` / `.env.uat` / `.env.prd` and fill in values per environment.
> The local Compose stack publishes MinIO on host port `9002` (console on `9003`) — set `OBJECTSTORAGE_ENDPOINT=http://localhost:9002` when running the service outside Docker.

## Maven Commands

```bash
# Build and test (skip Checkstyle during development)
./mvnw clean verify -Dcheckstyle.skip=true

# Run tests only
./mvnw test -Dcheckstyle.skip=true

# Explicit Checkstyle check
./mvnw checkstyle:check

# Coverage report → target/site/jacoco/index.html
./mvnw jacoco:report

# Production build
./mvnw clean package -Pproduction
```

## Docker

```bash
# Build image
docker build -t iqkv/docintelligence-catalog-service:latest .

# Run full stack (service + dependencies)
docker compose -f compose.container.yaml up -d
```

## Monitoring

| Endpoint                   | Description                 |
| -------------------------- | --------------------------- |
| `GET /actuator/health`     | Liveness + readiness probes |
| `GET /actuator/metrics`    | Application metrics         |
| `GET /actuator/prometheus` | Prometheus scrape endpoint  |
| `GET /swagger-ui.html`     | API documentation           |
| `GET /` (on port 9003)     | MinIO Console               |
| `GET /` (on port 3000)     | Grafana dashboards          |
| `GET /` (on port 9090)     | Prometheus UI               |

## Project Structure

```
.
├── docker/
│   ├── postgres/       # DB initialization scripts (init-catalog.sql)
│   ├── prometheus/     # Prometheus configuration
│   └── grafana/        # Grafana dashboards and datasources
├── src/main/java/com/iqkv/docintelligence/catalogservice/
│   ├── mastervenue/    # Master venue catalog — tenant read-only + admin full CRUD
│   │   ├── dto/
│   │   ├── AdminMasterVenueRestResource.java
│   │   ├── MasterVenueRestResource.java
│   │   ├── MasterVenueService.java
│   │   └── MasterVenueServiceImpl.java
│   ├── venue/          # Tenant venue catalog — tenant CRUD + admin full CRUD + semantic search + assets + text contents + smart notes + enrichment
│   │   ├── dto/
│   │   ├── AdminVenueAssetImportRestResource.java
│   │   ├── AdminVenueAssetRestResource.java
│   │   ├── AdminVenueRestResource.java
│   │   ├── AdminVenueSmartNoteRestResource.java
│   │   ├── AdminVenueTextContentRestResource.java
│   │   ├── VenueAssetImportRestResource.java
│   │   ├── VenueAssetRestResource.java
│   │   ├── VenueAssetService.java
│   │   ├── VenueAssetServiceImpl.java
│   │   ├── VenueEnrichmentAssistRestResource.java
│   │   ├── VenueEnrichmentAssistantService.java
│   │   ├── VenueRestResource.java
│   │   ├── VenueService.java
│   │   ├── VenueServiceImpl.java
│   │   ├── VenueSmartNoteRestResource.java
│   │   ├── VenueSmartNoteService.java
│   │   ├── VenueSmartNoteServiceImpl.java
│   │   ├── VenueTextContentRestResource.java
│   │   ├── VenueTextContentService.java
│   │   └── VenueTextContentServiceImpl.java
│   ├── venueask/       # AI venue chat — one-shot ask + persistent chat sessions (RAG with citations)
│   ├── ping/           # Reachability probes across the three security tiers
│   ├── infrastructure/ # Spring config, security, MyBatis, RabbitMQ setup
│   └── shared/         # Common exceptions, utilities, value objects
```

## License

This project is licensed under the Apache License. See the [LICENSE](LICENSE) file for details.

## Branch Strategy

> **Template note:** The strategy below is the default shipped with this template. Replace it with whatever model fits your team — update branch names, CI triggers, and protection rules to match.

This template uses **scaled trunk-based development**:

- `dev` is the trunk — always stable and deployable
- Short-lived feature/bugfix branches merge into `dev` via pull request
- Releases are cut from `dev` as annotated tags (`v1.2.0`) — no separate release branch

```
dev  ← trunk
├── feature/*
├── bugfix/*
├── improvement/*
├── hotfix/*
└── rfc/*
```

## Contributing

Please read our [Contributing Guidelines](.github/CONTRIBUTING.md) and [Code of Conduct](.github/CODE_OF_CONDUCT.md).

---

## Architecture

- **Ollama**: LLM connectivity configured via `spring.ai.ollama.*` (`SPRING_AI_OLLAMA_BASE_URL`, `SPRING_AI_OLLAMA_CHAT_OPTIONS_MODEL`)
- **AI / RAG**: the `venueask` slice answers questions over the tenant's own venues, grounding the model in the venue profile, extracted text chunks and assets, and returning the cited sources; the one-shot `ask` surface and the persistent `chat` sessions both degrade to `answered=false` when the model is unavailable
- **Persistence**: MyBatis with XML mappers + PostgreSQL; Liquibase manages schema migrations
- **Object storage**: MinIO S3-compatible client (`OBJECTSTORAGE_*`); the `catalog-assets` bucket stays private and clients receive presigned URLs
- **Messaging**: RabbitMQ consumer for IAM tenant provisioning events (`tenant.created` / `tenant.updated`) bound to the shared `iqkv.events` exchange; `iqkv.messaging.rabbitmq.enabled` toggle — disabled in base, enabled per profile
- **Security**: Spring Security + OAuth2 Resource Server; RS256 JWT validated via public key; `@PreAuthorize` on every endpoint
- **Multi-tenancy**: `ROLLOUT_MODE` (`MULTI_TENANT` | `SINGLE_TENANT`) — must be identical across all platform services
- **Credential convention**: DB users follow `svc_{service}_dba`, RabbitMQ users follow `svc_{service}_rmq`
- **Observability**: Micrometer + Prometheus; structured JSON logging with Logstash encoder; health probes for Kubernetes
- **GitHub Integration**: Issue templates, labels, Dependabot, and CI workflows
- **Quality Tools**: Checkstyle, JaCoCo (60% gate), ArchUnit, commit convention enforcement

> See [AGENTS.md](AGENTS.md) for repository structure, DDD patterns, and agent guidelines.
