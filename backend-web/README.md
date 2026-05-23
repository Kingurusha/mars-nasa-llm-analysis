# backend-web

`backend-web` is the main API used by the web frontend. It handles user accounts, JWT authentication, user collections, saved analysis records, and acts as a facade in front of `data-service` and `analysis-service`.

The frontend does not call the catalog and analysis services directly. The usual request flow is:

```text
frontend-web -> backend-web -> data-service
frontend-web -> backend-web -> data-service -> analysis-service
```

For image analysis, `backend-web` first loads the selected image and metadata from `data-service`, sends them to `analysis-service`, then stores the returned answer in PostgreSQL as an analysis record owned by the current user.

## Main responsibilities

`backend-web` covers the user-facing backend part of the system:

- registration and login;
- JWT token generation and validation;
- protected API endpoints for authenticated users;
- proxy/facade endpoints for image search, image details, similar images, filter options, and image files;
- user-created image collections;
- saved LLM analysis records;
- error handling for validation, authentication, local database errors, and downstream service failures.

It does not ingest planetary data, generate embeddings, store image files, or call OpenAI directly. Those parts are handled by other services.

## Tech stack

- Java
- Spring Boot
- Spring Web
- Spring Security
- Spring Data JPA
- Spring Validation
- Spring Actuator
- PostgreSQL
- JJWT
- Maven

The project uses a traditional Spring MVC stack and `RestClient` for HTTP calls to the internal services.

## Project structure

```text
backend-web/
├── Dockerfile
├── mvnw
├── mvnw.cmd
├── pom.xml
└── src/
    ├── main/
    │   ├── java/cz/cvut/fel/mars/serviceweb/
    │   │   ├── ServiceWebApplication.java
    │   │   ├── client/
    │   │   │   ├── AnalysisClient.java
    │   │   │   ├── CatalogImageClient.java
    │   │   │   └── ExternalServiceException.java
    │   │   ├── common/
    │   │   │   ├── error/
    │   │   │   └── mapper/
    │   │   ├── config/
    │   │   ├── controller/
    │   │   ├── domain/
    │   │   ├── repository/
    │   │   ├── security/
    │   │   └── service/
    │   └── resources/
    │       └── application.properties
    └── test/
        └── java/cz/cvut/fel/mars/serviceweb/
            └── ServiceWebApplicationTests.java
```

## Runtime configuration

Configuration is loaded from `src/main/resources/application.properties` and can be overridden with environment variables.

| Variable | Required | Description |
|---|---:|---|
| `SERVER_PORT` | no | HTTP port for this service. Default: `8081`. |
| `SPRING_DATASOURCE_URL` | yes | JDBC URL for PostgreSQL. |
| `SPRING_DATASOURCE_USERNAME` | yes | PostgreSQL username. |
| `SPRING_DATASOURCE_PASSWORD` | yes | PostgreSQL password. Keep the real value in `.env` or local environment variables. |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | no | Hibernate schema mode. Default: `update`. |
| `CATALOG_SERVICE_BASE_URL` | yes | Base URL for image catalog calls. In Docker Compose it points to `data-service` with the `/api/images` prefix. |
| `CATALOG_SERVICE_TIMEOUT_SECONDS` | no | Timeout for catalog requests. Default: `10`. |
| `ANALYSIS_SERVICE_BASE_URL` | yes | Base URL for analysis calls. In Docker Compose it points to `analysis-service` with the `/api` prefix. |
| `ANALYSIS_SERVICE_TIMEOUT_SECONDS` | no | Timeout for analysis requests. Default: `60`. |
| `JWT_SECRET` | yes | Secret used to sign JWT tokens. The configured value must be at least 32 characters long. Do not commit real secrets. |
| `JWT_EXPIRATION_MINUTES` | no | JWT lifetime in minutes. Default: `1440`. |
| `CORS_ALLOWED_ORIGINS` | no | Comma-separated allowed frontend origins. Default: `http://localhost:5173,http://localhost:3000`. |

The Docker Compose configuration passes these variables from the root `.env` file and service-specific values.

## Running with Docker Compose

From the repository root:

```bash
docker compose up --build backend-web
```

The service depends on:

- `postgres`
- `data-service`
- `analysis-service`

In the provided `docker-compose.yml`, `backend-web` is exposed on localhost port `8081`:

```text
http://localhost:8081
```

The frontend service uses this backend as its API entry point.

## Running locally without Docker

Start PostgreSQL, `data-service`, and `analysis-service` first. Then run from the `backend-web` directory:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/<database-name>
export SPRING_DATASOURCE_USERNAME=<postgres-user>
export SPRING_DATASOURCE_PASSWORD=<postgres-password>
export CATALOG_SERVICE_BASE_URL=http://localhost:8083/api/images
export ANALYSIS_SERVICE_BASE_URL=http://localhost:8082/api
export JWT_SECRET=<at-least-32-characters-secret>
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/<database-name>"
$env:SPRING_DATASOURCE_USERNAME="<postgres-user>"
$env:SPRING_DATASOURCE_PASSWORD="<postgres-password>"
$env:CATALOG_SERVICE_BASE_URL="http://localhost:8083/api/images"
$env:ANALYSIS_SERVICE_BASE_URL="http://localhost:8082/api"
$env:JWT_SECRET="<at-least-32-characters-secret>"
./mvnw.cmd spring-boot:run
```

The service runs on:

```text
http://localhost:8081
```

## Build

Build with Maven:

```bash
./mvnw clean package
```

Build without running tests:

```bash
./mvnw -DskipTests package
```

The Dockerfile uses a multi-stage build:

1. build the application with Maven;
2. copy the generated JAR into a JRE image;
3. start it with `java -jar app.jar`.

The `pom.xml` sets `java.version` to `17`. The Dockerfile builds and runs the service using Eclipse Temurin 21 images.

## Authentication

Authentication is JWT-based.

Public endpoints:

```text
POST /api/auth/register
POST /api/auth/login
GET  /api/v1/images/{imageId}/file
```

All other endpoints require:

```http
Authorization: Bearer <jwt-token>
```

The token contains:

- subject: username;
- claim `userId`: internal user UUID;
- issue timestamp;
- expiration timestamp.

Passwords are stored as BCrypt hashes. There are no roles or authorities in the current implementation; authenticated users have access only to their own collections and analysis records through user-specific repository queries.

## API endpoints

### Register

```http
POST /api/auth/register
Content-Type: application/json
```

Request:

```json
{
  "username": "user1",
  "password": "password123"
}
```

Validation:

- `username`: required, 3-100 characters;
- `password`: required, 6-100 characters.

Response:

```json
{
  "userId": "<uuid>",
  "username": "user1",
  "token": "<jwt-token>"
}
```

If the username already exists, the service returns `409 Conflict`.

### Login

```http
POST /api/auth/login
Content-Type: application/json
```

Request:

```json
{
  "username": "user1",
  "password": "password123"
}
```

Response:

```json
{
  "userId": "<uuid>",
  "username": "user1",
  "token": "<jwt-token>"
}
```

Invalid credentials return `401 Unauthorized`.

### Current user profile

```http
GET /api/users/me
Authorization: Bearer <jwt-token>
```

Response:

```json
{
  "id": "<uuid>",
  "username": "user1",
  "createdAt": "2026-05-22T12:00:00Z"
}
```

## Image facade API

These endpoints call `data-service`. `backend-web` does not perform search or image storage itself.

### Search images

```http
POST /api/v1/images/search
Authorization: Bearer <jwt-token>
Content-Type: application/json
```

Request:

```json
{
  "query": "layered surface on Mars",
  "mission": "<mission-filter>",
  "instrument": "<instrument-filter>",
  "limit": 10
}
```

Fields are optional. If the request body is missing or `limit` is not provided, the service uses a default search limit of `3` before forwarding the request to `data-service`.

Validation:

- `limit`: minimum `1`, maximum `100`.

Response:

```json
[
  {
    "productId": "<image-product-id>",
    "bucket": "<bucket>",
    "objectKey": "<object-key>",
    "kind": "<kind>",
    "mission": "<mission>",
    "instrument": "<instrument>",
    "score": 0.123,
    "source": "SEMANTIC"
  }
]
```

Possible `source` values used by the DTO are:

```text
SEMANTIC
RANDOM
SIMILAR
```

### Get image details

```http
GET /api/v1/images/{imageId}
Authorization: Bearer <jwt-token>
```

Response:

```json
{
  "productId": "<image-product-id>",
  "productType": "<product-type>",
  "mission": "<mission>",
  "instrument": "<instrument>",
  "instrumentHost": "<instrument-host>",
  "spacecraft": "<spacecraft>",
  "target": "<target>",
  "startTime": "2026-05-22T12:00:00Z",
  "stopTime": "2026-05-22T12:00:00Z",
  "labelUrl": "<label-url>",
  "dataUrl": "<data-url>",
  "browseUrl": "<browse-url>",
  "thumbnailUrl": "<thumbnail-url>",
  "fetchedAt": "2026-05-22T12:00:00Z",
  "bucket": "<bucket>",
  "objectKey": "<object-key>"
}
```

### Get similar images

```http
GET /api/v1/images/{imageId}/similar?limit=5
Authorization: Bearer <jwt-token>
```

If `limit` is not provided, the service uses `5`.

Validation:

- `limit`: minimum `1`, maximum `100`.

Response format is the same as image search results.

### Get filter options

```http
GET /api/v1/images/filter-options
Authorization: Bearer <jwt-token>
```

Response:

```json
{
  "missions": ["<mission>"],
  "instruments": ["<instrument>"]
}
```

### Get image file

```http
GET /api/v1/images/{imageId}/file
```

This endpoint is public in the current security configuration. It fetches the file bytes from `data-service`, forwards the content type and content length when available, and returns the image inline.

The response also sets public cache control with a max age of one hour.

## Collections API

Collections are stored in the `backend-web` database and are always tied to the authenticated user.

### List collections

```http
GET /api/collections
Authorization: Bearer <jwt-token>
```

Response:

```json
[
  {
    "id": "<collection-id>",
    "name": "Interesting Mars images",
    "description": "Images selected during exploration.",
    "imageCount": 2,
    "createdAt": "2026-05-22T12:00:00Z",
    "updatedAt": "2026-05-22T12:00:00Z"
  }
]
```

### Get collection details

```http
GET /api/collections/{collectionId}
Authorization: Bearer <jwt-token>
```

Response:

```json
{
  "id": "<collection-id>",
  "name": "Interesting Mars images",
  "description": "Images selected during exploration.",
  "images": [
    {
      "id": "<collection-image-row-id>",
      "imageId": "<image-product-id>",
      "mission": "<mission>",
      "instrument": "<instrument>",
      "target": "<target>",
      "thumbnailUrl": "<thumbnail-url>",
      "browseUrl": "<browse-url>",
      "imageFileUrl": "http://localhost:8081/api/v1/images/<image-product-id>/file",
      "addedAt": "2026-05-22T12:00:00Z"
    }
  ],
  "createdAt": "2026-05-22T12:00:00Z",
  "updatedAt": "2026-05-22T12:00:00Z"
}
```

### Create collection

```http
POST /api/collections
Authorization: Bearer <jwt-token>
Content-Type: application/json
```

Request:

```json
{
  "name": "Interesting Mars images",
  "description": "Images selected during exploration."
}
```

Validation:

- `name`: required, max 150 characters;
- `description`: optional, max 2000 characters.

### Update collection

```http
PUT /api/collections/{collectionId}
Authorization: Bearer <jwt-token>
Content-Type: application/json
```

Request:

```json
{
  "name": "Updated collection name",
  "description": "Updated description."
}
```

Validation is the same as collection creation.

### Delete collection

```http
DELETE /api/collections/{collectionId}
Authorization: Bearer <jwt-token>
```

Returns `204 No Content`.

### Add image to collection

```http
POST /api/collections/{collectionId}/images
Authorization: Bearer <jwt-token>
Content-Type: application/json
```

Request:

```json
{
  "imageId": "<image-product-id>"
}
```

When adding an image, the service asks `data-service` for image details and stores a snapshot of selected fields:

- image id;
- mission;
- instrument;
- target;
- thumbnail URL;
- browse URL;
- generated backend image file URL.

The same image cannot be added twice to the same collection. Duplicate inserts return `409 Conflict`.

### Remove image from collection

```http
DELETE /api/collections/{collectionId}/images/{imageId}
Authorization: Bearer <jwt-token>
```

Returns `204 No Content`.

## Analysis API

Analysis records are stored in PostgreSQL and tied to the authenticated user.

### Analyze image

```http
POST /api/v1/analysis
Authorization: Bearer <jwt-token>
Content-Type: application/json
```

Request:

```json
{
  "imageId": "<image-product-id>",
  "prompt": "Describe the visible surface features."
}
```

Validation:

- `imageId`: required;
- `prompt`: required.

Internal flow:

1. load the current user from PostgreSQL;
2. load image metadata from `data-service`;
3. load image bytes from `data-service`;
4. build an analysis request containing the image, prompt, metadata, and MIME type;
5. call `analysis-service`;
6. store the returned answer and metadata as an `analysis_records` row;
7. return the saved record.

Response:

```json
{
  "id": "<analysis-record-id>",
  "userId": "<user-id>",
  "imageId": "<image-product-id>",
  "prompt": "Describe the visible surface features.",
  "answer": "<generated-answer>",
  "model": "<model-name>",
  "responseTimeMs": 1234,
  "openAiResponseId": "<response-id>",
  "analyzedAt": "2026-05-22T12:00:00Z",
  "mimeType": "image/jpeg",
  "imageMetadata": {
    "productId": "<image-product-id>",
    "mission": "<mission>",
    "instrument": "<instrument>",
    "target": "<target>"
  },
  "usage": {},
  "createdAt": "2026-05-22T12:00:00Z"
}
```

The `imageMetadata` object is built from the image details returned by `data-service`. It includes product information, mission/instrument/target fields, URLs, timestamps, bucket, and object key when those fields are available.

### List my analysis records

```http
GET /api/v1/analysis
Authorization: Bearer <jwt-token>
```

Returns the current user's records ordered by creation time descending.

### Get one analysis record

```http
GET /api/v1/analysis/{recordId}
Authorization: Bearer <jwt-token>
```

The record must belong to the authenticated user.

### Delete analysis record

```http
DELETE /api/v1/analysis/{recordId}
Authorization: Bearer <jwt-token>
```

Returns `204 No Content`.

## Database tables

The service uses JPA entities and lets Hibernate manage schema updates when `SPRING_JPA_HIBERNATE_DDL_AUTO=update`.

Main tables used by this service:

| Table | Purpose |
|---|---|
| `users` | Registered users. Stores username, BCrypt password hash, and creation timestamp. |
| `collections` | User-created image collections. |
| `collection_images` | Images saved inside collections. Enforces uniqueness for `(collection_id, image_id)`. |
| `analysis_records` | Saved analysis results, including prompt, answer, model, response time, metadata JSON, usage JSON, and timestamps. |

`image_metadata` and `usage_data` in `analysis_records` are stored as PostgreSQL `jsonb` columns.

## Downstream service calls

### data-service

Configured by:

```text
CATALOG_SERVICE_BASE_URL
CATALOG_SERVICE_TIMEOUT_SECONDS
```

The base URL must already include the image API prefix. In Docker Compose:

```text
http://data-service:8083/api/images
```

The client appends paths such as:

```text
/search
/{imageId}
/{imageId}/similar
/filter-options
/{imageId}/file
```

### analysis-service

Configured by:

```text
ANALYSIS_SERVICE_BASE_URL
ANALYSIS_SERVICE_TIMEOUT_SECONDS
```

The base URL must already include the `/api` prefix. In Docker Compose:

```text
http://analysis-service:8082/api
```

The client calls:

```text
POST /analysis
```

## Error format

Errors are returned as a structured JSON object:

```json
{
  "timestamp": "2026-05-22T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "path": "/api/collections",
  "validationErrors": {
    "name": "must not be blank"
  }
}
```

Common error codes:

| Code | When it happens |
|---|---|
| `VALIDATION_ERROR` | Request body or request parameter validation failed. |
| `AUTHENTICATION_FAILED` | Login failed or authentication exception occurred. |
| `REQUEST_ERROR` | A controller or service threw a `ResponseStatusException`. |
| `EXTERNAL_SERVICE_ERROR` | `data-service` or `analysis-service` returned an error response. |
| `EXTERNAL_SERVICE_UNAVAILABLE` | HTTP call to an external service failed before a valid response was received. |
| `INTERNAL_SERVER_ERROR` | Unexpected server-side error. |

Downstream 5xx errors are mapped to `502 Bad Gateway`. A downstream `408` is mapped to `504 Gateway Timeout`.

## CORS

Allowed origins are configured by:

```text
CORS_ALLOWED_ORIGINS
```

Allowed methods:

```text
GET, POST, PUT, PATCH, DELETE, OPTIONS
```

Allowed headers:

```text
Authorization, Content-Type, Accept
```

Exposed headers:

```text
Authorization, Content-Disposition
```

Credentials are disabled in the current CORS configuration.

## Actuator

Only the health endpoint is exposed by configuration:

```http
GET /actuator/health
```

The Spring Security configuration does not explicitly mark this endpoint as public, so it is treated like other protected endpoints unless the security configuration is changed.

## Notes and limitations

- The service has no role-based access control. User isolation is based on authenticated user id checks in collection and analysis queries.
- The image file endpoint is public in the current security configuration.
- The service stores collection image metadata as a snapshot taken when the image is added to a collection.
- The service does not refresh saved collection image fields if the catalog metadata changes later.
- Analysis records are saved after a successful response from `analysis-service`. If the analysis call fails, no analysis record is stored.
- Real secrets such as database passwords and `JWT_SECRET` should stay outside the repository.
