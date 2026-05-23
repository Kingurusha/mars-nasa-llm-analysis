# analysis-service

`analysis-service` is the image analysis microservice of the Mars/NASA image catalog system. It receives an image, an optional user prompt, and optional image metadata, then sends this context to the OpenAI Responses API and returns a structured analysis result.

In the full system this service is not called directly from the frontend. The usual flow is:

```text
frontend-web -> backend-web -> analysis-service -> OpenAI Responses API
```

`backend-web` is responsible for fetching the selected image and metadata from the catalog side of the system, calling this service, and storing the returned analysis record.

## What this service does

The service has one main responsibility: generate a text answer for a selected image.

It does the following:

1. accepts an image as bytes in a JSON request;
2. accepts a user prompt and metadata as context;
3. converts the image bytes into a base64 data URL;
4. sends the image, prompt, metadata, and system instruction to the OpenAI Responses API;
5. extracts the generated text from the OpenAI response;
6. returns the answer together with model name, response time, OpenAI response id, timestamp, and usage data.

The service does not store analysis results. Persistence is handled by `backend-web`.

## Tech stack

- Java
- Spring Boot
- Spring WebFlux
- Spring Validation
- Spring Actuator
- Maven
- OpenAI Responses API

The service uses WebFlux `WebClient` for the external OpenAI request.

## Project structure

```text
analysis-service/
├── Dockerfile
├── HELP.md
├── mvnw
├── mvnw.cmd
├── pom.xml
└── src/
    ├── main/
    │   ├── java/cz/cvut/fel/mars/serviceanalysis/
    │   │   ├── ServiceAnalysisApplication.java
    │   │   ├── api/
    │   │   │   ├── AnalyzeController.java
    │   │   │   ├── GlobalExceptionHandler.java
    │   │   │   └── dto/
    │   │   │       ├── AnalyzeRequest.java
    │   │   │       └── AnalyzeResponse.java
    │   │   ├── client/
    │   │   │   ├── OpenAiClient.java
    │   │   │   └── OpenAiRequestException.java
    │   │   └── service/
    │   │       └── AnalyzeService.java
    │   └── resources/
    │       └── application.yaml
    └── test/
        └── java/cz/cvut/fel/mars/serviceanalysis/
            └── ServiceAnalysisApplicationTests.java
```

## Runtime configuration

Configuration is defined in `src/main/resources/application.yaml` and can be overridden with environment variables.

| Variable | Required | Description |
|---|---:|---|
| `SERVER_PORT` | no | Port used by the Spring Boot application. Default in `application.yaml` is `8090`. In Docker Compose it is set to `8082`. |
| `OPENAI_API_KEY` | yes | API key used to call the OpenAI API. Do not commit real keys. |
| `OPENAI_MODEL` | no | OpenAI model used for image analysis. Default: `gpt-5-mini`. |
| `SPRING_CODEC_MAX_IN_MEMORY_SIZE` | no | Maximum in-memory buffer size for WebFlux codecs. Docker Compose sets it to `10MB`. |

The service also exposes the Actuator health endpoint. In `application.yaml`, only `health` is exposed over HTTP.

## Running with Docker Compose

From the root of the repository:

```bash
docker compose up --build analysis-service
```

In the provided `docker-compose.yml`, the service is configured as:

```yaml
analysis-service:
  build:
    context: ./analysis-service
  container_name: mars-analysis-service
  restart: always
  environment:
    SERVER_PORT: 8082
    OPENAI_API_KEY: ${OPENAI_API_KEY}
    SPRING_CODEC_MAX_IN_MEMORY_SIZE: 10MB
  ports:
    - "127.0.0.1:8082:8082"
```

The service is available locally on:

```text
http://localhost:8082
```

Inside the Docker network, other services use:

```text
http://analysis-service:8082/api
```

`backend-web` calls the analysis endpoint through this base URL.

## Running locally without Docker

From the `analysis-service` directory:

```bash
export OPENAI_API_KEY=<your-openai-api-key>
export SERVER_PORT=8082
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
$env:OPENAI_API_KEY="<your-openai-api-key>"
$env:SERVER_PORT="8082"
./mvnw.cmd spring-boot:run
```

The service can also use its default port from `application.yaml` if `SERVER_PORT` is not set:

```text
http://localhost:8090
```

For consistency with the rest of the project, use port `8082` during local development.

## Build

Build the service with Maven:

```bash
./mvnw clean package
```

Build without running tests:

```bash
./mvnw -DskipTests package
```

The Dockerfile uses a multi-stage build:

1. builds the application with Maven;
2. copies the generated JAR into a smaller JRE image;
3. starts the application with `java -jar app.jar`.

## API

### Health check

```http
GET /actuator/health
```

Example response:

```json
{
  "status": "UP"
}
```

### Analyze image

```http
POST /api/analysis
Content-Type: application/json
Accept: application/json
```

Request body:

```json
{
  "image": "<base64-encoded-image-bytes>",
  "prompt": "Describe the visible surface features.",
  "metadata": {
    "target": "Mars",
    "mission": "Example mission name",
    "instrument": "Example instrument name"
  },
  "mimeType": "image/jpeg"
}
```

Fields:

| Field | Type | Required | Description |
|---|---|---:|---|
| `image` | base64 string | yes | Image bytes. In Java this is received as `byte[]`, so JSON clients send it as a base64 string. |
| `prompt` | string | no in this service | User instruction/question. If it is missing or blank, the service uses `Analyze the image.` internally. |
| `metadata` | object | no | Additional context about the image. It is passed to the model as supporting information. |
| `mimeType` | string | no | Image MIME type. If missing, blank, or not starting with `image/`, the service uses `image/jpeg`. |

Response body:

```json
{
  "answer": "Generated analysis text.",
  "model": "gpt-5-mini",
  "responseTimeMs": 1234,
  "openAiResponseId": "resp_...",
  "analyzedAt": "2026-05-22T12:00:00Z",
  "usage": {
    "input_tokens": 123,
    "output_tokens": 456,
    "total_tokens": 579
  }
}
```

Fields:

| Field | Description |
|---|---|
| `answer` | Text extracted from the OpenAI response. |
| `model` | Model reported by OpenAI. If the response does not contain a model, the configured model name is returned. |
| `responseTimeMs` | Time measured by the service for the OpenAI request and response mapping. |
| `openAiResponseId` | Response id returned by OpenAI. |
| `analyzedAt` | Timestamp when the service finished processing the response. |
| `usage` | Usage object returned by OpenAI, if present. Otherwise an empty object. |

## Example request with curl

```bash
IMAGE_BASE64=$(base64 -w 0 ./example.jpg)

curl -X POST http://localhost:8082/api/analysis \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d "{
    \"image\": \"${IMAGE_BASE64}\",
    \"prompt\": \"Describe the visible surface features.\",
    \"metadata\": {
      \"target\": \"Mars\"
    },
    \"mimeType\": \"image/jpeg\"
  }"
```

On macOS, `base64` may wrap output differently. A safer variant is:

```bash
IMAGE_BASE64=$(base64 < ./example.jpg | tr -d '\n')
```

## OpenAI request format

`OpenAiClient` sends a request to:

```http
POST https://api.openai.com/v1/responses
```

The request contains:

- configured model name;
- system instructions;
- one user message;
- one `input_text` item containing the user prompt and metadata;
- one `input_image` item containing the image as a base64 data URL;
- image detail set to `auto`.

The current system instruction tells the model to:

- answer primarily from the image;
- use metadata only as supporting context;
- avoid inventing details not visible in the image or not supported by metadata;
- state uncertainty when the image is unclear or the request cannot be answered reliably;
- keep the answer medium-length and focused.

This is important because the service is used for grounded image interpretation, not for unrestricted general chat.

## MIME type handling

The service accepts `mimeType` from the request, but it normalizes it before creating the data URL.

Current behavior:

- missing MIME type -> `image/jpeg`;
- blank MIME type -> `image/jpeg`;
- value that does not start with `image/` -> `image/jpeg`;
- valid image MIME type -> lowercased and used as provided.

Examples:

| Input | Used MIME type |
|---|---|
| `image/jpeg` | `image/jpeg` |
| `image/png` | `image/png` |
| empty value | `image/jpeg` |
| `application/octet-stream` | `image/jpeg` |

## Error handling

The service has a global exception handler.

If the OpenAI request fails with a non-2xx status, the service returns:

```http
502 Bad Gateway
```

Response shape:

```json
{
  "timestamp": "2026-05-22T12:00:00Z",
  "status": 502,
  "error": "OpenAI request failed",
  "openAiStatus": 401,
  "message": "Image analysis is temporarily unavailable"
}
```

For unexpected internal errors, the service returns:

```http
500 Internal Server Error
```

Response shape:

```json
{
  "timestamp": "2026-05-22T12:00:00Z",
  "status": 500,
  "error": "Internal server error",
  "message": "Unexpected analysis service error"
}
```

The OpenAI error body is stored inside `OpenAiRequestException`, but the public API response does not return it to the caller.

## How it is used by backend-web

`backend-web` calls this service through `AnalysisClient`.

The configured base URL in Docker Compose is:

```text
ANALYSIS_SERVICE_BASE_URL=http://analysis-service:8082/api
```

The backend sends requests to:

```text
POST /analysis
```

Because the base URL already includes `/api`, the final internal URL is:

```text
http://analysis-service:8082/api/analysis
```

`backend-web` also stores the returned data as an analysis record, including:

- selected image id;
- user prompt;
- generated answer;
- model;
- response time;
- OpenAI response id;
- analysis timestamp;
- image MIME type;
- image metadata;
- usage object.

## Validation notes

The service validates only the fields declared in `AnalyzeRequest`.

Current validation in this service:

| Field | Validation |
|---|---|
| `image` | must not be null and must not be empty |
| `prompt` | no validation in `analysis-service` |
| `metadata` | no validation |
| `mimeType` | no validation, normalized internally |

In the normal application flow, `backend-web` requires a non-blank prompt before it calls this service. Direct callers should still send a meaningful prompt if they need a specific answer.

## Operational notes

- The service requires internet access to call the OpenAI API.
- The service does not use a database.
- The service does not read images from MinIO directly.
- The service does not know about users, collections, or image ids.
- The request image is passed through the application as JSON/base64, so very large images are not ideal for this endpoint.
- The WebFlux codec memory limit is configured as `10MB` in Docker Compose.
- The generated answer depends on the configured OpenAI model and can change between calls.

## Common problems

### Missing OpenAI API key

If `OPENAI_API_KEY` is not set, the application may fail during startup or fail when trying to create/use the OpenAI client. Set the variable before starting the service.

### OpenAI returns 401 or 403

Check that the API key is valid and available inside the running container or local shell.

### OpenAI returns 400

Check the request payload. Common causes are invalid image data, unsupported image format, or a request that is too large.

### Request body is too large

The service receives the image as base64 in JSON. If the request exceeds configured codec limits, reduce the image size or increase `SPRING_CODEC_MAX_IN_MEMORY_SIZE` with care.

### Service works locally but not from backend-web

Check that `ANALYSIS_SERVICE_BASE_URL` in `backend-web` points to the correct base URL. In Docker Compose it should use the Docker service name:

```text
http://analysis-service:8082/api
```

For local development outside Docker it may need to point to:

```text
http://localhost:8082/api
```
