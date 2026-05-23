# Data Service

`data-service` is the catalog, ingestion, storage, and vector-search service for the Mars/NASA planetary image catalog system.

It is responsible for collecting image metadata from the NASA/PDS Imaging Atlas search endpoint, downloading browse-quality image files, storing structured catalog data in PostgreSQL, storing image objects in MinIO, indexing image embeddings in Qdrant, and exposing catalog/search APIs used by the rest of the application.

The service is implemented as a Spring Boot application and is intended to run as one backend microservice inside the full Docker Compose environment.

---

## 1. Main responsibilities

The service covers four main areas:

1. **Ingestion management**
   - create, update, pause, resume, and run ingestion profiles;
   - store ingestion progress per profile;
   - prevent multiple ingestion runs from executing at the same time.

2. **NASA/PDS Atlas data ingestion**
   - query the configured NASA/PDS Imaging Atlas Solr endpoint;
   - transform returned archive records into local catalog entities;
   - normalize selected metadata fields;
   - download image files used by the web catalog.

3. **Catalog storage**
   - store product metadata in PostgreSQL;
   - store downloaded image files in MinIO;
   - store local object references and object status in PostgreSQL.

4. **Search and retrieval API**
   - semantic text-to-image search through the embedding service and Qdrant;
   - image-to-image similarity search;
   - metadata-based filtering by mission and instrument;
   - image details and image file retrieval.

---

## 2. Role in the system

`data-service` is not the public user backend. The frontend normally communicates with `backend-web`, and `backend-web` calls this service for catalog-related operations.

Typical service relationships:

```text
frontend-web
    |
    v
backend-web
    |
    v
data-service
    |---------------------> PostgreSQL
    |---------------------> MinIO
    |---------------------> Qdrant
    |---------------------> embedding-service
    |
    v
NASA/PDS Imaging Atlas search endpoint
```

The service does not perform user authentication. It exposes internal catalog APIs and expects to be used behind the application backend or inside a controlled deployment environment.

---

## 3. Technology stack

- **Java / Spring Boot**: main application framework.
- **Spring Web MVC**: REST API implementation.
- **Spring Data JPA / Hibernate**: PostgreSQL persistence.
- **PostgreSQL**: relational storage for products, stored object references, ingestion profiles, and ingestion state.
- **MinIO**: object storage for downloaded image files.
- **Qdrant**: vector database for image embeddings and similarity search.
- **Embedding Service**: external internal service used to generate 512-dimensional CLIP-compatible image and text embeddings.
- **NASA/PDS Imaging Atlas Solr API**: external source of image metadata and source URLs.
- **Maven**: build system.
- **Docker**: containerized deployment.

Project configuration:

- Spring Boot version: `3.5.7`
- Java version in Maven project: `17`
- Docker build/runtime image: Eclipse Temurin 21
- Main class: `cz.cvut.fel.mars.servicedata.ServiceDataApplication`

---

## 4. Directory structure

```text
data-service/
├── Dockerfile
├── pom.xml
├── src/main/java/cz/cvut/fel/mars/servicedata/
│   ├── ServiceDataApplication.java
│   ├── catalog/
│   │   ├── api/                 # Image catalog REST controllers and DTOs
│   │   ├── domain/              # AtlasProduct, StoredObject, enums
│   │   ├── repository/          # JPA repositories
│   │   ├── service/             # Catalog, image, search and storage services
│   │   └── storage/             # MinIO configuration and object key builder
│   ├── common/
│   │   ├── config/              # Async ingestion executor configuration
│   │   ├── error/               # API exceptions and global error handler
│   │   └── util/                # Utility classes
│   ├── infrastructure/
│   │   ├── http/                # HTTP downloader for external image files
│   │   └── vector/              # Embedding and Qdrant clients
│   ├── ingestion/
│   │   ├── api/                 # Ingestion profile REST API
│   │   ├── domain/              # IngestionProfile and IngestionState
│   │   ├── etl/                 # Extract-transform-load pipeline
│   │   ├── repository/          # Ingestion repositories
│   │   └── service/             # Profile, state, and run services
│   └── vector/                  # DTOs and vector indexing service
└── src/main/resources/
    ├── application.properties
    └── ingestion-profiles.yml
```

---

## 5. Configuration

The service is configured mainly through environment variables.

### 5.1 Required environment variables

| Variable | Description | Example |
|---|---|---|
| `SERVER_PORT` | HTTP port for this service. | `8083` |
| `SPRING_DATASOURCE_URL` | JDBC URL for PostgreSQL. | `jdbc:postgresql://postgres:5432/mars` |
| `SPRING_DATASOURCE_USERNAME` | PostgreSQL username. | `mars` |
| `SPRING_DATASOURCE_PASSWORD` | PostgreSQL password. | `change-me` |
| `MINIO_ENDPOINT` | MinIO endpoint URL. | `http://minio:9000` |
| `MINIO_ACCESS_KEY` | MinIO access key. | `minioadmin` |
| `MINIO_SECRET_KEY` | MinIO secret key. | `minioadmin` |
| `MINIO_BUCKET` | Bucket used for image objects. Defaults to `atlas`. | `atlas` |
| `EMBEDDING_SERVICE_BASE_URL` | Base URL of the embedding service. | `http://embedding-service:8000` |
| `QDRANT_BASE_URL` | Base URL of Qdrant REST API. | `http://qdrant:6333` |
| `QDRANT_COLLECTION` | Qdrant collection name. Defaults to `atlas_images_v1`. | `atlas_images_v1` |

### 5.2 Optional environment variables

| Variable | Description | Default |
|---|---|---|
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Hibernate schema mode. | `update` |

### 5.3 External Atlas endpoint

The NASA/PDS Imaging Atlas search endpoint is configured in `src/main/resources/ingestion-profiles.yml`:

```yaml
atlas:
  ingestion:
    base-url: "https://pds-imaging.jpl.nasa.gov/solr/pds_archives/search"
```

This endpoint is used by the ingestion extractor to fetch Solr JSON pages.

---

## 6. Running the service

### 6.1 Running with Docker Compose

In normal development and evaluation, run the service from the repository root through Docker Compose:

```bash
docker compose up --build data-service
```

For the whole system:

```bash
docker compose up --build
```

In the provided Docker Compose setup, `data-service` is exposed locally on:

```text
http://localhost:8083
```

The service depends on:

- `postgres`
- `qdrant`
- `minio`
- `embedding-service`

### 6.2 Running locally without Docker

When running locally from the `data-service` directory, PostgreSQL, MinIO, Qdrant, and the embedding service must already be available.

Example:

```bash
cd data-service

export SERVER_PORT=8083
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/mars
export SPRING_DATASOURCE_USERNAME=mars
export SPRING_DATASOURCE_PASSWORD=change-me
export SPRING_JPA_HIBERNATE_DDL_AUTO=update
export MINIO_ENDPOINT=http://localhost:9000
export MINIO_ACCESS_KEY=minioadmin
export MINIO_SECRET_KEY=minioadmin
export MINIO_BUCKET=atlas
export EMBEDDING_SERVICE_BASE_URL=http://localhost:8000
export QDRANT_BASE_URL=http://localhost:6333
export QDRANT_COLLECTION=atlas_images_v1

./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
cd data-service

$env:SERVER_PORT="8083"
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/mars"
$env:SPRING_DATASOURCE_USERNAME="mars"
$env:SPRING_DATASOURCE_PASSWORD="change-me"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO="update"
$env:MINIO_ENDPOINT="http://localhost:9000"
$env:MINIO_ACCESS_KEY="minioadmin"
$env:MINIO_SECRET_KEY="minioadmin"
$env:MINIO_BUCKET="atlas"
$env:EMBEDDING_SERVICE_BASE_URL="http://localhost:8000"
$env:QDRANT_BASE_URL="http://localhost:6333"
$env:QDRANT_COLLECTION="atlas_images_v1"

./mvnw spring-boot:run
```

### 6.3 Health check

```bash
curl http://localhost:8083/actuator/health
```

Expected successful response:

```json
{
  "status": "UP"
}
```

---

## 7. Qdrant collection setup

The service expects the Qdrant collection to exist before semantic search or ingestion indexing is used. The collection is not created automatically by the service.

The prepared configuration is stored in the repository root under:

```text
based_prepared_data_for_ingestion/qdrant-atlas-images-v1.json
```

Current configuration:

```json
{
  "vectors": {
    "size": 512,
    "distance": "Cosine"
  }
}
```

Create the collection:

```bash
curl -i -X PUT "http://localhost:6333/collections/atlas_images_v1" \
  -H "Content-Type: application/json" \
  --data-binary "@based_prepared_data_for_ingestion/qdrant-atlas-images-v1.json"
```

PowerShell:

```powershell
curl.exe -i -X PUT "http://localhost:6333/collections/atlas_images_v1" `
  -H "Content-Type: application/json" `
  --data-binary "@based_prepared_data_for_ingestion/qdrant-atlas-images-v1.json"
```

The collection must match the embedding dimension returned by the embedding service. The current Java client validates that both text and image embeddings have dimension `512`.

---

## 8. Data model

### 8.1 `AtlasProduct`

`AtlasProduct` represents one NASA/PDS Atlas product in the local catalog.

Important fields:

| Field | Meaning |
|---|---|
| `productId` | NASA/PDS product identifier. Used as the main deduplication key. |
| `atlasProductType` | Product type, for example `EDR`, `RDR`, or another Atlas category. |
| `instrumentId` | Instrument identifier, for example `HIRISE`, `MARDI`, `MI`. |
| `instrumentHostId` | Instrument host or spacecraft identifier, for example `MRO` or `ODY`. |
| `atlasSpacecraftName` | Human-readable spacecraft name. |
| `atlasMissionName` | Mission name used for filtering and display. |
| `targetName` | Target body, for example `MARS`. |
| `startTime` / `stopTime` | Observation time range when available. |
| `atlasLabelUrl` | URL of the archive label file. |
| `atlasDataUrl` | URL of the original data product. |
| `atlasBrowseUrl` | URL of the browse-quality image used by the web catalog. |
| `atlasThumbnailUrl` | URL of the thumbnail image when available. |
| `fetchedAt` | Time when the record was ingested or refreshed. |

The database table has a unique constraint on `product_id`, so repeated ingestion updates the existing product instead of creating duplicate records.

### 8.2 `StoredObject`

`StoredObject` represents a file stored in MinIO and linked to an `AtlasProduct`.

Important fields:

| Field | Meaning |
|---|---|
| `atlasProduct` | Owning catalog product. |
| `kind` | Logical object type: `THUMBNAIL`, `BROWSE`, `DATA`, or `LABEL`. |
| `status` | Storage status: `STORED`, `FAILED`, or `SKIPPED`. |
| `bucket` | MinIO bucket name. |
| `objectKey` | Object key inside MinIO. |
| `sourceUrl` | Original or normalized source URL. |
| `createdAt` | Local record creation time. |

Only `BROWSE` objects are currently downloaded and indexed by the ingestion transformer.

### 8.3 `IngestionProfile`

`IngestionProfile` defines one ingestion query configuration.

Important fields:

| Field | Meaning |
|---|---|
| `profileKey` | Unique profile identifier. |
| `enabled` | Whether the profile can be run. |
| `q` | Main Solr query. Defaults to `*:*`. |
| `fq` | List of Solr filter queries. |
| `rows` | Number of Solr records requested per page. Defaults to `20`. |
| `fl` | Optional field list passed to Solr. Empty means the default response fields. |
| `maxPagesPerRun` | Maximum number of pages processed in one run. |
| `maxProductsPerRun` | Maximum number of transformed products processed in one run. |

### 8.4 `IngestionState`

`IngestionState` stores progress for each profile.

Important fields:

| Field | Meaning |
|---|---|
| `profileKey` | Related ingestion profile key. |
| `lastProductId` | Last processed product ID. |
| `nextStart` | Next Solr `start` offset to request. |
| `lastUpdate` | Last state update timestamp. |

The service resumes from the saved `nextStart` automatically when the same profile is run again.

---

## 9. Ingestion workflow

The ingestion pipeline is implemented as an ETL process.

### 9.1 Extract

Class: `AtlasSearchExtractor`

The extractor builds a Solr request from the selected `IngestionProfile`:

- `q`
- `fq`
- `rows`
- `fl`
- `start`
- `wt=json`

It calls the configured NASA/PDS Imaging Atlas endpoint and reads:

- `response.docs`
- `response.numFound`
- last `PRODUCT_ID` on the page

### 9.2 Transform

Class: `AtlasProductTransformer`

The transformer converts each Solr document into a `TransformedAtlasProduct`.

It extracts and normalizes fields such as:

- `PRODUCT_ID`
- `ATLAS_PRODUCT_TYPE`
- `INSTRUMENT_ID`
- `INSTRUMENT_HOST_ID`
- `ATLAS_SPACECRAFT_NAME`
- `ATLAS_MISSION_NAME`
- `TARGET_NAME`
- `START_TIME`
- `STOP_TIME`
- `ATLAS_LABEL_URL`
- `ATLAS_DATA_URL`
- `ATLAS_BROWSE_URL`
- `ATLAS_THUMBNAIL_URL`

It also applies small normalization rules:

- `Mars Reconnaissance Orbiter` with host `MRO` is stored as mission `MRO`;
- `2001 Mars Odyssey` with host `ODY` is stored as mission `ODY`;
- if the host is missing but the mission name is recognized, the host is inferred as `MRO` or `ODY`.

At the moment, the transformer creates one download task for the `BROWSE` image URL.

### 9.3 Load

Class: `AtlasLoadService`

For each transformed product:

1. The product metadata is upserted into PostgreSQL by `AtlasProductService`.
2. Each download task is processed.
3. The source URL is normalized.
4. The image file is downloaded.
5. The file is validated.
6. The file is written to MinIO.
7. A `StoredObject` record is upserted.
8. If the object is a `BROWSE` image, it is indexed in Qdrant.

If a file is intentionally rejected, the service stores a `SKIPPED` status. If an unexpected error occurs, it stores a `FAILED` status.

### 9.4 Indexing

Classes:

- `BrowseImageIndexingService`
- `VectorIndexService`
- `EmbeddingClient`
- `QdrantClient`

For a stored `BROWSE` image:

1. `VectorIndexService` sends image bytes to the embedding service.
2. The embedding service returns a 512-dimensional vector.
3. The service builds a deterministic Qdrant point ID from `productId` using UUID v5.
4. The vector is upserted into Qdrant.
5. Payload metadata is stored together with the point.

Payload fields:

```json
{
  "productId": "...",
  "bucket": "...",
  "objectKey": "...",
  "kind": "BROWSE",
  "mission": "...",
  "spacecraft": "...",
  "instrument": "...",
  "instrumentHost": "..."
}
```

This payload is later used to return search results without requiring a separate database join for every hit.

---

## 10. Image validation and URL normalization

Before an image is stored and indexed, the service validates it to avoid indexing invalid or low-quality files.

### 10.1 URL normalization

Class: `ImageDownloadUrlNormalizer`

Current normalization:

- trims the URL;
- defaults missing scheme to `https`;
- rewrites legacy host `pdsimg.jpl.nasa.gov` to `pds-imaging.jpl.nasa.gov`;
- collapses repeated slashes in the path.

### 10.2 Direct image URL validation

Class: `ImageDownloadUrlValidator`

For image objects, the source URL must point directly to one of the supported image extensions:

- `.jpg`
- `.jpeg`
- `.png`
- `.webp`
- `.gif`

If the browse URL is not a direct image file, the object is marked as `SKIPPED` with reason `BROWSE_URL_IS_NOT_DIRECT_IMAGE_FILE`.

### 10.3 Image quality validation

Class: `ImageQualityValidator`

The image must pass basic visual quality checks:

| Check | Rule |
|---|---|
| Decoding | Image must be readable by `ImageIO`. |
| Minimum width | At least `128` pixels. |
| Minimum height | At least `128` pixels. |
| Luminance variation | Standard deviation must be at least `3.0`. |
| Color variation | At least `8` unique sampled quantized colors. |

Possible skip reasons include:

- `EMPTY_IMAGE`
- `UNSUPPORTED_IMAGE_FORMAT`
- `IMAGE_TOO_SMALL`
- `LOW_VISUAL_VARIANCE`
- `IMAGE_DECODE_FAILED`

---

## 11. Object key format in MinIO

Object keys are generated by `ObjectKeyBuilder`.

Format:

```text
{instrumentHostId}/{instrumentId}/{atlasProductType}/{productId}/{kind}.{extension}
```

Example:

```text
MRO/HIRISE/RDR/ESP_012345_0987/browse.jpg
```

Unsafe characters are replaced with underscores. If a field is missing, a fallback value is used, for example:

- `unknown_host`
- `unknown_instrument`
- `unknown_type`
- `unknown_product_id`

The file extension is inferred from the source URL path when possible.

---

## 12. Search behavior

### 12.1 Semantic search

Endpoint:

```text
POST /api/images/search
```

When `query` is non-empty:

1. The service sends the query text to the embedding service.
2. The embedding service returns a 512-dimensional text vector.
3. The vector is searched in Qdrant.
4. Optional exact-match Qdrant filters are applied for `mission` and `instrument`.
5. Results are returned as ranked `ImageSearchResult` objects.

The result source is `SEMANTIC`.

### 12.2 Random metadata search

If `query` is empty or missing, the service does not call Qdrant. Instead, it returns random stored `BROWSE` images from PostgreSQL, optionally filtered by `mission` and `instrument`.

The result source is `RANDOM`.

This behavior is useful for initial gallery browsing or when the user only applies metadata filters.

### 12.3 Similar image search

Endpoint:

```text
GET /api/images/{imageId}/similar
```

The service:

1. Loads the selected image's stored `BROWSE` object from MinIO.
2. Sends the image bytes to the embedding service.
3. Searches Qdrant by the resulting image vector.
4. Excludes the selected `productId` from the results.
5. Returns similar image results.

The result source is `SIMILAR`.

### 12.4 Limit normalization

For semantic search:

- default: `3`
- minimum: `3`
- maximum: `10`

For similar image search:

- default: `5`
- minimum: `1`
- maximum: `10`

---

## 13. REST API

Base URL in local Docker Compose setup:

```text
http://localhost:8083
```

### 13.1 Image catalog API

#### Get filter options

```http
GET /api/images/filter-options
```

Returns available missions and instruments based only on stored `BROWSE` objects with status `STORED`.

Example response:

```json
{
  "missions": ["MRO", "Mars Science Laboratory"],
  "instruments": ["HIRISE", "MARDI"]
}
```

#### Get image details

```http
GET /api/images/{imageId}
```

Returns metadata and local object information for one product.

Example response:

```json
{
  "productId": "ESP_012345_0987",
  "productType": "RDR",
  "mission": "MRO",
  "instrument": "HIRISE",
  "instrumentHost": "MRO",
  "spacecraft": "Mars Reconnaissance Orbiter",
  "target": "MARS",
  "startTime": "2009-01-01T00:00:00Z",
  "stopTime": "2009-01-01T00:10:00Z",
  "labelUrl": "https://...",
  "dataUrl": "https://...",
  "browseUrl": "https://...jpg",
  "thumbnailUrl": "https://...jpg",
  "fetchedAt": "2026-01-01T12:00:00Z",
  "bucket": "atlas",
  "objectKey": "MRO/HIRISE/RDR/ESP_012345_0987/browse.jpg"
}
```

Error if not found:

```json
{
  "message": "Image not found",
  "code": "IMAGE_NOT_FOUND"
}
```

#### Get image file

```http
GET /api/images/{imageId}/file
```

Returns the stored browse image bytes from MinIO.

Response headers include:

```text
Cache-Control: public, max-age=3600
Content-Type: image/jpeg | image/png | image/webp | image/gif | application/octet-stream
```

Error if file is not found:

```json
{
  "message": "Image file not found",
  "code": "IMAGE_FILE_NOT_FOUND"
}
```

#### Search images

```http
POST /api/images/search
Content-Type: application/json
```

Request body:

```json
{
  "query": "dark dunes on Mars",
  "mission": "MRO",
  "instrument": "HIRISE",
  "limit": 5
}
```

Fields:

| Field | Required | Description |
|---|---:|---|
| `query` | No | Natural-language search query. If empty, random metadata browsing is used. |
| `mission` | No | Exact mission filter. |
| `instrument` | No | Exact instrument filter. |
| `limit` | No | Number of results. Normalized by service limits. |

Example response:

```json
[
  {
    "productId": "ESP_012345_0987",
    "bucket": "atlas",
    "objectKey": "MRO/HIRISE/RDR/ESP_012345_0987/browse.jpg",
    "kind": "BROWSE",
    "mission": "MRO",
    "instrument": "HIRISE",
    "score": 0.8231,
    "source": "SEMANTIC"
  }
]
```

Example random browsing request:

```json
{
  "query": "",
  "mission": "MRO",
  "instrument": "HIRISE",
  "limit": 6
}
```

In this case, `score` is `null` and `source` is `RANDOM`.

#### Find similar images

```http
GET /api/images/{imageId}/similar?limit=5
```

Example response:

```json
[
  {
    "productId": "ESP_111111_2222",
    "bucket": "atlas",
    "objectKey": "MRO/HIRISE/RDR/ESP_111111_2222/browse.jpg",
    "kind": "BROWSE",
    "mission": "MRO",
    "instrument": "HIRISE",
    "score": 0.7912,
    "source": "SIMILAR"
  }
]
```

---

### 13.2 Ingestion profile API

#### List profiles

```http
GET /api/ingestion/profiles
```

#### Get one profile

```http
GET /api/ingestion/profiles/{profileKey}
```

#### Create profile

```http
POST /api/ingestion/profiles
Content-Type: application/json
```

Example:

```json
{
  "profileKey": "mro-hirise-rdr-mars",
  "enabled": true,
  "q": "*:*",
  "fq": [
    "ATLAS_INSTRUMENT_NAME:hirise",
    "ATLAS_PRODUCT_TYPE:RDR",
    "INSTRUMENT_HOST_ID:mro",
    "TARGET_NAME:mars"
  ],
  "rows": 20,
  "fl": [],
  "maxPagesPerRun": 2,
  "maxProductsPerRun": 100
}
```

Successful creation returns HTTP `201`.

If the profile already exists:

```json
{
  "message": "Ingestion profile already exists",
  "code": "INGESTION_PROFILE_ALREADY_EXISTS"
}
```

#### Update profile

```http
PUT /api/ingestion/profiles/{profileKey}
Content-Type: application/json
```

Only fields present in the request are applied. The path `profileKey` identifies the profile being updated.

#### Pause profile

```http
POST /api/ingestion/profiles/{profileKey}/pause
```

Sets `enabled=false`.

#### Resume profile

```http
POST /api/ingestion/profiles/{profileKey}/resume
```

Sets `enabled=true`.

#### Run one profile

```http
POST /api/ingestion/profiles/{profileKey}/run
```

Starts an asynchronous ingestion run for the selected profile and returns HTTP `202`.

Example response:

```json
{
  "message": "Ingestion profile run started",
  "code": "INGESTION_PROFILE_RUN_STARTED"
}
```

If another ingestion run is already active:

```json
{
  "message": "Another ingestion run is already active: profile:mro-hirise-rdr-mars",
  "code": "INGESTION_ALREADY_RUNNING"
}
```

#### Run all enabled profiles

```http
POST /api/ingestion/profiles/run-all
```

Starts one asynchronous run that sequentially processes all enabled profiles.

#### Pause all profiles

```http
POST /api/ingestion/profiles/pause-all
```

Sets all profiles to `enabled=false` and returns the updated profile list.

#### Get run status

```http
GET /api/ingestion/profiles/run-status
```

Example when running:

```json
{
  "message": "Ingestion is running: profile:mro-hirise-rdr-mars",
  "code": "INGESTION_RUNNING"
}
```

Example when idle:

```json
{
  "message": "Ingestion is not running",
  "code": "INGESTION_IDLE"
}
```

---

## 14. Prepared ingestion profiles

The repository contains prepared ingestion profile JSON files in:

```text
based_prepared_data_for_ingestion/
```

Available prepared profiles:

| File | Profile key | Purpose |
|---|---|---|
| `profile-mro.json` | `mro-hirise-rdr-mars` | MRO HiRISE RDR Mars products. |
| `profile-msl-mardi.json` | `msl-mardi-mars` | Mars Science Laboratory MARDI Mars products. |
| `profile-mer-spirit-mi.json` | `mer-spirit-mi-mars` | Mars Exploration Rover Spirit Microscopic Imager products. |

Upload a profile:

```bash
curl -i -X POST "http://localhost:8083/api/ingestion/profiles" \
  -H "Content-Type: application/json" \
  --data-binary "@based_prepared_data_for_ingestion/profile-mro.json"
```

Run it:

```bash
curl -i -X POST "http://localhost:8083/api/ingestion/profiles/mro-hirise-rdr-mars/run"
```

Check status:

```bash
curl -i "http://localhost:8083/api/ingestion/profiles/run-status"
```

---

## 15. Error handling

The service uses a common JSON error response:

```json
{
  "message": "Human-readable message",
  "code": "MACHINE_READABLE_CODE"
}
```

Custom API exceptions:

| Exception | HTTP status | Typical use |
|---|---:|---|
| `BadRequestException` | `400` | Invalid request body or missing required fields. |
| `NotFoundException` | `404` | Missing image, file, or ingestion profile. |
| `ConflictException` | `409` | Duplicate profile or ingestion run already active. |

Unexpected exceptions are returned as:

```json
{
  "message": "An unexpected error occurred",
  "code": "INTERNAL_ERROR"
}
```

---

## 16. Important implementation details

### 16.1 Single ingestion run at a time

`IngestionRunService` uses an `AtomicBoolean` and a single-thread task executor. This means only one ingestion run can be active at a time.

This is intentional because ingestion writes to PostgreSQL, MinIO, and Qdrant, and overlapping runs could create unnecessary load or inconsistent progress updates.

### 16.2 Ingestion progress is persistent

Progress is stored in the `IngestionState` table. If a run stops after processing some documents, the next run for the same profile continues from the saved `nextStart` offset.

### 16.3 Product and object upserts

Product records are upserted by `productId`.

Stored object records are upserted by product and object kind. Therefore, re-running ingestion can refresh metadata and object references without creating duplicate product rows for the same NASA/PDS product.

### 16.4 Qdrant point IDs are deterministic

The vector point ID is generated from the product ID using UUID v5. This allows the service to upsert the same product repeatedly without creating duplicate vector points.

### 16.5 Qdrant collection compatibility matters

The service expects 512-dimensional vectors. If the embedding model changes, the Qdrant collection configuration must also be changed or recreated.

### 16.6 Search filters are exact-match filters

The `mission` and `instrument` filters are passed to Qdrant as exact payload matches. The values must match the payload values stored during indexing.

### 16.7 Metadata filters are derived from stored browse images

`/api/images/filter-options` returns only missions and instruments that have successfully stored `BROWSE` objects. Products without a stored browse image do not appear in filter options.

---

## 17. Build and test commands

From the `data-service` directory:

```bash
./mvnw clean package
```

Skip tests:

```bash
./mvnw -DskipTests package
```

Run tests:

```bash
./mvnw test
```

Build Docker image manually:

```bash
docker build -t mars-data-service .
```

Run Docker image manually:

```bash
docker run --rm -p 8083:8083 \
  -e SERVER_PORT=8083 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/mars \
  -e SPRING_DATASOURCE_USERNAME=mars \
  -e SPRING_DATASOURCE_PASSWORD=change-me \
  -e MINIO_ENDPOINT=http://host.docker.internal:9000 \
  -e MINIO_ACCESS_KEY=minioadmin \
  -e MINIO_SECRET_KEY=minioadmin \
  -e MINIO_BUCKET=atlas \
  -e EMBEDDING_SERVICE_BASE_URL=http://host.docker.internal:8000 \
  -e QDRANT_BASE_URL=http://host.docker.internal:6333 \
  -e QDRANT_COLLECTION=atlas_images_v1 \
  mars-data-service
```

---

## 18. Typical setup sequence

For a clean local environment:

1. Start infrastructure and services:

```bash
docker compose up --build
```

2. Create the Qdrant collection:

```bash
curl -i -X PUT "http://localhost:6333/collections/atlas_images_v1" \
  -H "Content-Type: application/json" \
  --data-binary "@based_prepared_data_for_ingestion/qdrant-atlas-images-v1.json"
```

3. Upload one or more ingestion profiles:

```bash
curl -i -X POST "http://localhost:8083/api/ingestion/profiles" \
  -H "Content-Type: application/json" \
  --data-binary "@based_prepared_data_for_ingestion/profile-mer-spirit-mi.json"
```

4. Start ingestion:

```bash
curl -i -X POST "http://localhost:8083/api/ingestion/profiles/mer-spirit-mi-mars/run"
```

5. Monitor ingestion:

```bash
curl -i "http://localhost:8083/api/ingestion/profiles/run-status"
```

6. Check available filters:

```bash
curl -i "http://localhost:8083/api/images/filter-options"
```

7. Search the catalog:

```bash
curl -i -X POST "http://localhost:8083/api/images/search" \
  -H "Content-Type: application/json" \
  -d '{"query":"rocky Martian surface","limit":5}'
```

---

## 19. Operational notes

- The service requires network access to the NASA/PDS Imaging Atlas endpoint during ingestion.
- The embedding service must be available during ingestion and semantic search.
- Qdrant must contain a compatible collection before vector upserts and vector search are used.
- MinIO bucket creation is handled by the service before object upload, and the Docker Compose setup also includes `minio-init` for initial bucket creation.
- The service uses Hibernate `ddl-auto=update` by default in the provided environment. For production-like deployments, explicit database migrations would be preferable.
- The current implementation indexes browse images only. Raw scientific data files and labels are stored as URLs in metadata, but they are not downloaded by the current transformer.
- There is no scheduled ingestion job. Ingestion is started manually through the REST API.
- There is no authentication inside `data-service`; it should be deployed behind trusted internal services.

---

## 20. Known limitations

- The service currently supports only a limited set of metadata filters in the search API: `mission` and `instrument`.
- Similarity search uses the selected stored browse image as the query image. If the image file is missing, similarity search cannot run.
- The ingestion transformer currently creates a download task only for the browse image URL.
- Qdrant collection creation is manual.
- Image validation uses simple heuristic checks. It filters obviously unusable images, but it does not guarantee scientific relevance.
- Search scores are Qdrant/vector similarity scores and should be interpreted as ranking signals, not as guaranteed semantic correctness.
- The service stores analysis-independent catalog data only. LLM analysis records are handled by other services in the system.

---

## 21. Quick endpoint summary

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/actuator/health` | Service health check. |
| `GET` | `/api/images/filter-options` | List available mission and instrument filters. |
| `GET` | `/api/images/{imageId}` | Get product metadata and local browse object reference. |
| `GET` | `/api/images/{imageId}/file` | Get stored browse image bytes from MinIO. |
| `GET` | `/api/images/{imageId}/similar?limit=5` | Find visually/semantically similar images. |
| `POST` | `/api/images/search` | Search images by text query and optional metadata filters. |
| `GET` | `/api/ingestion/profiles` | List ingestion profiles. |
| `GET` | `/api/ingestion/profiles/{profileKey}` | Get one ingestion profile. |
| `POST` | `/api/ingestion/profiles` | Create ingestion profile. |
| `PUT` | `/api/ingestion/profiles/{profileKey}` | Update ingestion profile. |
| `POST` | `/api/ingestion/profiles/{profileKey}/pause` | Disable one profile. |
| `POST` | `/api/ingestion/profiles/{profileKey}/resume` | Enable one profile. |
| `POST` | `/api/ingestion/profiles/{profileKey}/run` | Start async ingestion for one profile. |
| `POST` | `/api/ingestion/profiles/run-all` | Start async ingestion for all enabled profiles. |
| `POST` | `/api/ingestion/profiles/pause-all` | Disable all profiles. |
| `GET` | `/api/ingestion/profiles/run-status` | Check whether ingestion is currently running. |
