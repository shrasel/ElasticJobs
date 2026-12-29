# ElasticJobs (RoleSearch)

> **A full-stack job search platform built to show what modern search engines can do on their own.** Powered by **Elasticsearch 8.x** or **OpenSearch 3.x** (switchable with a single env var), featuring Hybrid Search, Dense Vector Semantic Matching, Transparent Resume Discovery, Typo Tolerance, and Geo-Radius Filtering — with zero relational databases and zero external vector stores.

I built ElasticJobs because I wanted a clean, production-minded reference architecture where the search engine *is* the entire data and retrieval layer. Everything — full-text ranking, autocomplete, faceted filtering, geospatial queries, and 384-dimensional vector kNN — runs natively inside Elasticsearch or OpenSearch behind a fast Java 21 + Spring Boot API and a lightweight, zero-framework web UI.

---

## What's Inside

- **Dual Search Engine Support (`Elasticsearch` or `OpenSearch`)**: Switch between Elasticsearch 8.x (default, including Elastic Cloud Serverless) and self-managed OpenSearch 3.x via `SEARCH_PROVIDER`. The UI automatically displays the active search engine, version, and enabled capabilities from `/api/v1/search-engine`.
- **Hybrid, Semantic & Keyword Search**: Toggle between **Hybrid** (keyword + vector), **Semantic** (384-dim HNSW cosine similarity), and **Keyword** (weighted BM25 + fuzzy matching) right from the search bar.
- **Transparent Resume Matching**: Upload a resume (`PDF`, `DOCX`, `DOC`, or `TXT`, up to 4 MB) or paste text to explore matching roles. Files are validated by detected MIME type, parsed in memory with Apache Tika without being stored, and annotated with transparent **matched skills** and **experience level** signals while preserving vector similarity order on ties.
- **Instant Autocomplete & Geo-Radius Filtering**: Sub-20ms `search_as_you_type` suggestions plus `geo_point` radius filtering and multi-faceted filters (workplace, experience level, salary floor, visa sponsorship).
- **Clean, Accessible Workspace UI**: Mobile-first **RoleSearch** interface built with semantic HTML5, vanilla CSS, and ES6 JavaScript — fast to load, easy to read, and free of frontend framework bloat.

---

## System Architecture

```mermaid
graph TD
    Client["User Browser"]

    subgraph Monorepo ["ElasticJobs Monorepo"]
        subgraph FrontendLayer ["Frontend Service (Port 3000 / 80)"]
            Nginx["NGINX Alpine (Reverse Proxy & Static Server)"]
            UI["RoleSearch Web App (HTML5 / CSS / ES6)"]
        end

        subgraph BackendLayer ["Backend Service (Port 8090)"]
            SpringBoot["Spring Boot 3.3.4 (Java 21 Virtual Threads)"]
            SearchAdapter["Search Provider Layer (Elasticsearch 8.x / OpenSearch 3.x)"]
            ResumeEngine["ResumeDocumentService (Apache Tika) + ResumeInsights"]
        end

        subgraph DataLayer ["Search & Data Layer (Port 9200 / 9201)"]
            Engine["Elasticsearch 8.15+ or OpenSearch 3.x"]
            InvertedIndex["BM25 Inverted Index"]
            VectorIndex["HNSW 384-Dim Vector Index"]
            SpatialIndex["BKD-Tree Geo-Point Index"]
            NgramTrie["Search-As-You-Type Trie"]
        end
    end

    Client -->|Static Assets| Nginx
    Client -->|API Requests: /api/v1/*| Nginx
    Nginx -->|Reverse Proxy| SpringBoot
    SpringBoot -->|In-Memory Parsing & Skill Signals| ResumeEngine
    SpringBoot -->|Hybrid / kNN / Geo / Facets| SearchAdapter
    SearchAdapter -->|HTTP / JSON| Engine

    Engine --> InvertedIndex
    Engine --> VectorIndex
    Engine --> SpatialIndex
    Engine --> NgramTrie
```

---

## Search & Matching Capabilities

| # | Capability | How It Works Under the Hood |
|---|---|---|
| 1 | **Weighted Keyword & Boolean** | `multi_match` / `query_string` with field boosts (`title^4.0`, `skills^2.5`, `company^2.0`, `description^1.0`) |
| 2 | **Typo-Tolerant (Fuzzy)** | Levenshtein edit distance (`fuzziness: "AUTO:3,6"`, `prefix_length: 2`) + domain synonyms |
| 3 | **Instant Autocomplete** | `search_as_you_type` edge n-gram completion (<20ms) |
| 4 | **Geo-Radius & Location** | `geo_point` spatial index with `geo_distance` filtering and distance sorting |
| 5 | **Multi-Faceted Filtering** | Cached `filter` context with live aggregations for workplace, experience level, salary, and visa sponsorship |
| 6 | **Semantic Vector Search** | 384-dim `dense_vector` / `knn_vector` HNSW index with cosine similarity |
| 7 | **Hybrid Search** | Combines lexical relevance and dense vector similarity (RRF on Elasticsearch, hybrid scoring on OpenSearch) |
| 8 | **Resume Discovery & Insights** | Bounded in-memory Apache Tika parsing (`PDF`/`DOCX`/`DOC`/`TXT`, ≤4 MB), kNN matching, and exact listed-skill + experience level annotations |

---

## Repository Structure

```text
.
├── backend/                      # Java 21 + Spring Boot 3.3.4 API & embedded static UI
│   ├── src/main/java/            # Controllers, ES & OpenSearch services, ResumeDocumentService, ResumeInsights
│   ├── src/main/resources/       # application.yml and synced static frontend assets
│   ├── src/test/                 # JUnit 5 unit tests & Python search smoke script
│   ├── pom.xml                   # Maven dependencies (ES client, OpenSearch client, Tika, SpringDoc)
│   └── Dockerfile                # Multi-stage Alpine JRE container (non-root user)
├── frontend/                     # RoleSearch standalone web app (NGINX + HTML/CSS/JS)
│   ├── index.html                # Accessible semantic single-page UI & Resume Match dialog
│   ├── styles.css                # Calm light-theme design system & responsive layouts
│   ├── app.js                    # Search state, engine badge, and resume matching flow
│   ├── nginx.conf                # Reverse proxy (/api -> backend) with gzip & security headers
│   └── Dockerfile                # Multi-stage NGINX container
├── docker/                       # Local & production container orchestration
│   ├── docker-compose.yml        # Local Elasticsearch + Backend + Frontend stack
│   ├── docker-compose.prod.yml   # Hardened production compose config
│   ├── opensearch.local.yml      # Local single-node OpenSearch (loopback-only, no auth)
│   └── opensearch-oracle/        # Guide for free self-managed OpenSearch on Oracle Cloud
├── scripts/                      # setup.sh and healthcheck.sh
├── .github/workflows/            # CI, Docker publish, CodeQL, and production smoke test
├── vercel.json                   # Vercel Services config + branch deployment rules
├── Makefile                      # Everyday developer shortcuts
└── README.md
```

---

## Quickstart (Local Development)

### Prerequisites
- **Docker** & **Docker Compose**
- **Java 21** & **Maven 3.9+** (when running the backend directly)

### Option A: Full Stack with Elasticsearch (Docker)
```bash
# Verify prerequisites
./scripts/setup.sh

# Start Elasticsearch, Spring Boot backend, and NGINX frontend
make docker-up

# Run end-to-end health checks
make healthcheck
```

### Option B: Local Preview with OpenSearch (Free Self-Managed Engine)
```bash
# Start a local loopback-only OpenSearch container (port 9201)
docker compose -f docker/opensearch.local.yml up -d

# Run the backend pointed at OpenSearch
cd backend
SEARCH_PROVIDER=opensearch OPENSEARCH_URI=http://localhost:9201 mvn spring-boot:run
```
> **Note:** `docker/opensearch.local.yml` disables authentication and binds strictly to `127.0.0.1` for local development. Never expose it publicly.

### Access Locally
| Service | URL |
|---|---|
| **RoleSearch Web App** | http://localhost:3000 (Docker) or http://localhost:8090 (Spring Boot) |
| **Swagger / OpenAPI** | http://localhost:8090/swagger-ui/index.html |
| **Active Engine Info** | http://localhost:8090/api/v1/search-engine |

---

## Testing & Developer Commands

```bash
make dev           # Start local Elasticsearch and run Spring Boot
make test          # Run backend JUnit 5 test suite (ResumeDocumentServiceTest, ResumeInsightsTest)
make build         # Package backend JAR and verify frontend assets
make docker-up     # Start full Docker Compose stack
make docker-down   # Stop all containers
make healthcheck   # Verify search engine, backend, and frontend health
```

You can also run the end-to-end search smoke script against any running instance:
```bash
python3 backend/src/test/python/search_smoke.py http://localhost:8090
```

---

## Deployment & Branching (Vercel)

I deploy ElasticJobs on **Vercel Services** using two container services defined in [vercel.json](vercel.json):
- **Backend** (`backend/Dockerfile`) handles `/api/*`, `/actuator/*`, `/swagger-ui/*`, and `/v3/api-docs`.
- **Frontend** (`frontend/Dockerfile`) serves all other routes.

### Branching Strategy
To keep deployments predictable and avoid unnecessary container rebuilds on work-in-progress branches, [vercel.json](vercel.json) enforces a two-branch workflow via `git.deploymentEnabled`:
- **`main`** → **Production** (https://elasticjobs.vercel.app) — protected branch; merges trigger a production deploy followed by the GitHub `Production deployment smoke test` workflow.
- **`develop`** → **Preview** — dedicated always-on preview branch for testing changes live before promoting to `main`.
- **All other branches** → skipped automatically by Vercel (`"**": false`).

### Environment Variables
Because Elasticsearch/OpenSearch is stateful, point Vercel (**Production** and **Preview**) to your managed search cluster:

**Using Elasticsearch (default — e.g. Elastic Cloud / Serverless):**
```text
SEARCH_PROVIDER=elasticsearch
ELASTICSEARCH_URIS=https://<deployment-endpoint>:443
ELASTICSEARCH_API_KEY=<your-api-key>
```

**Using OpenSearch (self-managed — see [Oracle Always Free guide](docker/opensearch-oracle/README.md)):**
```text
SEARCH_PROVIDER=opensearch
OPENSEARCH_URI=https://<your-opensearch-host>
OPENSEARCH_USERNAME=<username>
OPENSEARCH_PASSWORD=<password>
```

On first startup, the backend automatically creates the `jobs_v1` index, attaches the `jobs` alias, and seeds sample job postings if the index is empty. Never commit credentials or API keys to the repository.

---

## License

Licensed under the [Apache License, Version 2.0](LICENSE).

Built and maintained by **Shahjahan Rasel** ([@shrasel](https://github.com/shrasel)).
