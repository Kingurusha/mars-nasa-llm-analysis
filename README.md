# Mars NASA LLM Analysis

This repository contains the full local setup for the planetary image catalog application.

The project is split into several services:

| Directory | Purpose |
|---|---|
| `frontend-web` | Web interface. |
| `backend-web` | Main backend for users, authentication, collections, and saved analysis records. |
| `data-service` | Catalog backend for ingestion, image metadata, object storage, vector indexing, search, and similarity. |
| `embedding-service` | Embedding API used by the Data Service. |
| `analysis-service` | LLM-based image analysis API. |
| `evaluation` | Benchmark scripts used during evaluation. |
| `implementation-tests` | Black-box system tests. |

Each service has its own `README.md` with more details. This root README focuses only on starting the system and preparing the initial catalog.

---

## Requirements

For the normal Docker Compose setup you need:

- Docker
- Docker Compose
- PowerShell or another terminal with `curl`
- an OpenAI API key if you want to use image analysis

The first build can take some time because Docker has to build all services and the embedding service has to prepare its Python dependencies and model files.

---

## 1. Configure environment variables

Create a `.env` file in the project root, next to `docker-compose.yml`.

The Docker Compose file expects these variables:

```env
POSTGRES_DB=<database-name>
POSTGRES_USER=<database-user>
POSTGRES_PASSWORD=<database-password>

MINIO_ROOT_USER=<minio-user>
MINIO_ROOT_PASSWORD=<minio-password>
MINIO_BUCKET=<bucket-name>

JWT_SECRET=<jwt-secret>
JWT_EXPIRATION_MINUTES=<expiration-in-minutes>

OPENAI_API_KEY=<openai-api-key>
```

Do not commit real secrets to the repository.

`OPENAI_API_KEY` is needed by `analysis-service`. The rest of the catalog can still be inspected without using LLM analysis, but requests to the analysis API require a valid key.

---

## 2. Check Docker volumes

The current `docker-compose.yml` uses local Windows paths for persistent data:

```text
D:/mars-docker-data/postgres
D:/mars-docker-data/qdrant
D:/mars-docker-data/minio
```

On Windows, create this directory before starting the project if it does not exist.

```powershell
mkdir D:\mars-docker-data
```

If you run the project on another machine or OS, update the volume paths in `docker-compose.yml` before starting the stack.

---

## 3. Start the application

From the project root:

```powershell
docker compose up --build
```

If you use the older Docker Compose command:

```powershell
docker-compose up --build
```

After startup, the main local URLs are:

| Component | URL |
|---|---|
| Frontend | `http://localhost:3000` |
| Backend Web API | `http://localhost:8081` |
| Data Service API | `http://localhost:8083` |
| Analysis Service API | `http://localhost:8082` |
| Embedding Service API | `http://localhost:8000` |
| Qdrant | `http://localhost:6333` |
| MinIO API | `http://localhost:9000` |
| MinIO Console | `http://localhost:9001` |
| PostgreSQL | `localhost:5432` |

The ports are bound to `127.0.0.1` in `docker-compose.yml`, so they are intended for local development.

---

## 4. Prepare the initial catalog

Before semantic search and similarity search can return results, the catalog has to be populated with image records, downloaded image objects, and vector embeddings.

Prepared files are stored in:

```text
based_prepared_data_for_ingestion/
```

The directory contains:

| File | Purpose |
|---|---|
| `qdrant-atlas-images-v1.json` | Qdrant collection configuration. |
| `profile-mer-spirit-mi.json` | Ingestion profile for `mer-spirit-mi-mars`. |
| `profile-mro.json` | Ingestion profile for `mro-hirise-rdr-mars`. |
| `profile-msl-mardi.json` | Ingestion profile for `msl-mardi-mars`. |

The examples below assume that Docker Compose is already running and that these services are available locally:

```text
http://localhost:8083
http://localhost:6333
```

### 4.1. Create the Qdrant collection

The vector collection must exist before ingestion writes image embeddings.

From the project root:

```powershell
curl.exe -i -X PUT "http://localhost:6333/collections/atlas_images_v1" `
  -H "Content-Type: application/json" `
  --data-binary "@based_prepared_data_for_ingestion/qdrant-atlas-images-v1.json"
```

Check existing Qdrant collections:

```powershell
curl.exe "http://localhost:6333/collections"
```

The collection is created manually on purpose. If the embedding model or vector size changes later, the Qdrant collection configuration should be updated explicitly instead of silently reusing an incompatible collection.

### 4.2. Upload ingestion profiles

Upload the prepared profiles to the Data Service.

MER Spirit MI Mars:

```powershell
curl.exe -i -X POST "http://localhost:8083/api/ingestion/profiles" `
  -H "Content-Type: application/json" `
  --data-binary "@based_prepared_data_for_ingestion/profile-mer-spirit-mi.json"
```

MRO HiRISE RDR Mars:

```powershell
curl.exe -i -X POST "http://localhost:8083/api/ingestion/profiles" `
  -H "Content-Type: application/json" `
  --data-binary "@based_prepared_data_for_ingestion/profile-mro.json"
```

MSL MARDI Mars:

```powershell
curl.exe -i -X POST "http://localhost:8083/api/ingestion/profiles" `
  -H "Content-Type: application/json" `
  --data-binary "@based_prepared_data_for_ingestion/profile-msl-mardi.json"
```

Check uploaded profiles:

```powershell
curl.exe -i "http://localhost:8083/api/ingestion/profiles"
```

### 4.3. Resume ingestion state if needed

If an earlier ingestion run was interrupted, restore the saved state before starting a new run:

```powershell
curl.exe -i -X POST "http://localhost:8083/api/ingestion/resume"
```

For a clean database, this step can be skipped.

### 4.4. Start ingestion and indexing

Start ingestion for one profile at a time.

MER Spirit MI Mars:

```powershell
curl.exe -i -X POST "http://localhost:8083/api/ingestion/profiles/mer-spirit-mi-mars/run"
```

MRO HiRISE RDR Mars:

```powershell
curl.exe -i -X POST "http://localhost:8083/api/ingestion/profiles/mro-hirise-rdr-mars/run"
```

MSL MARDI Mars:

```powershell
curl.exe -i -X POST "http://localhost:8083/api/ingestion/profiles/msl-mardi-mars/run"
```

During ingestion, the Data Service stores metadata in PostgreSQL, stores image objects in MinIO, generates embeddings through the Embedding Service, and writes vector points into the Qdrant collection `atlas_images_v1`.

### 4.5. Check ingestion status

```powershell
curl.exe -i "http://localhost:8083/api/ingestion/profiles/run-status"
```

When ingestion is complete, semantic search and similarity search can be used from the web interface.

---

## 5. Use the web interface

Open:

```text
http://localhost:3000
```

After the catalog has data, the web interface can be used for search, image details, collections, similarity search, and image analysis.

---

## 6. Stop or rebuild

Stop containers:

```powershell
docker compose down
```

Rebuild after code or dependency changes:

```powershell
docker compose up --build
```

Remove containers and local Docker networks without deleting the persistent host data:

```powershell
docker compose down
```

Persistent PostgreSQL, Qdrant, and MinIO data is stored in the host volume paths configured in `docker-compose.yml`.

---

## 7. Service documentation

More detailed documentation is stored inside the service directories:

```text
data-service/README.md
embedding-service/README.md
analysis-service/README.md
backend-web/README.md
frontend-web/README.md
evaluation/README.md
implementation-tests/README.md
```

Start with this root README for local setup. Use the service README files when changing or debugging a specific part of the system.
