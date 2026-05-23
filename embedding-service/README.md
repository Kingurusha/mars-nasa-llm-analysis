# Embedding Service

FastAPI service for generating normalized 512-dimensional embeddings for text queries and image bytes.

The service is used by `data-service` during ingestion, semantic search, and image similarity search. It does not store data itself. It only loads embedding models, receives text or image input, and returns a vector.

## What it does

`embedding-service` provides three HTTP endpoints:

- `GET /health` - returns service status and loaded model information.
- `POST /embed/text` - converts a text query into an embedding vector.
- `POST /embed/image-bytes` - converts raw image bytes into an embedding vector.

The returned vectors are used by `data-service` and stored/searched in Qdrant.

## Project structure

```text
embedding-service/
├── app/
│   └── main.py
├── Dockerfile
└── requirements.txt
```

Main files:

- `app/main.py` - FastAPI application, model loading, endpoints, vector normalization.
- `requirements.txt` - Python dependencies.
- `Dockerfile` - container image for Docker Compose.

## Technology stack

- Python 3.11
- FastAPI
- Uvicorn
- PyTorch
- Hugging Face Transformers
- Sentence Transformers
- Pillow
- NumPy

## Models

The service loads two models on startup.

| Purpose | Default model | Used by endpoint |
|---|---|---|
| Image embeddings | `openai/clip-vit-base-patch32` | `POST /embed/image-bytes` |
| Text embeddings | `sentence-transformers/clip-ViT-B-32-multilingual-v1` | `POST /embed/text` |

Both default models produce 512-dimensional vectors, which matches the expected vector size in the rest of the system.

The image endpoint uses the CLIP vision model and visual projection layer. The text endpoint uses the SentenceTransformer model directly.

## Runtime device

The service chooses the runtime device automatically:

```python
DEVICE = "cuda" if torch.cuda.is_available() else "cpu"
```

If CUDA is available inside the environment, the models run on GPU. Otherwise, they run on CPU.

In the default Docker Compose setup, no GPU-specific runtime is configured, so the service normally runs on CPU unless the deployment environment is changed.

## Configuration

Configuration is done through environment variables.

| Variable | Default | Description |
|---|---|---|
| `CLIP_MODEL_NAME` | `openai/clip-vit-base-patch32` | Hugging Face model used for image embeddings. |
| `TEXT_MODEL_NAME` | `sentence-transformers/clip-ViT-B-32-multilingual-v1` | SentenceTransformer model used for text embeddings. |
| `EMBEDDING_DIM` | `512` | Expected output vector dimension. |

`PORT` and `SERVER_PORT` are passed in `docker-compose.yml`, but the current Dockerfile command starts Uvicorn explicitly on port `8000`.

Changing `EMBEDDING_DIM` alone is not enough to change the real model output size. It is only used as a validation value inside the service. If another model with a different vector size is used, the Qdrant collection size and the `data-service` embedding checks must be updated as well.

## Docker Compose usage

In the root `docker-compose.yml`, the service is defined as:

```yaml
embedding-service:
  build:
    context: ./embedding-service
  container_name: mars-embedding-service
  restart: always
  environment:
    PORT: 8000
    SERVER_PORT: 8000
  ports:
    - "127.0.0.1:8000:8000"
```

The service is available:

- from the host machine at `http://127.0.0.1:8000`
- from other Docker services at `http://embedding-service:8000`

`data-service` uses this internal Docker URL through:

```text
EMBEDDING_SERVICE_URL=http://embedding-service:8000
EMBEDDING_SERVICE_BASE_URL=http://embedding-service:8000
```

## Running with Docker Compose

From the repository root:

```bash
docker compose up --build embedding-service
```

To run it together with the full system:

```bash
docker compose up --build
```

The first startup may take longer because the Hugging Face models have to be downloaded.

## Running locally without Docker

From the `embedding-service` directory:

```bash
python -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

On Windows PowerShell:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Optional model overrides:

```bash
export CLIP_MODEL_NAME=openai/clip-vit-base-patch32
export TEXT_MODEL_NAME=sentence-transformers/clip-ViT-B-32-multilingual-v1
export EMBEDDING_DIM=512
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

## API

FastAPI also exposes generated API documentation:

- Swagger UI: `http://127.0.0.1:8000/docs`
- OpenAPI JSON: `http://127.0.0.1:8000/openapi.json`

### `GET /health`

Returns basic status and model configuration.

Example:

```bash
curl http://127.0.0.1:8000/health
```

Example response:

```json
{
  "status": "ok",
  "device": "cpu",
  "dim": 512,
  "clipModel": "openai/clip-vit-base-patch32",
  "textModel": "sentence-transformers/clip-ViT-B-32-multilingual-v1"
}
```

`device` may be `cuda` if CUDA is available.

### `POST /embed/text`

Creates an embedding for a text query.

Request body:

```json
{
  "text": "mars crater with dark dunes"
}
```

Example:

```bash
curl -X POST http://127.0.0.1:8000/embed/text \
  -H "Content-Type: application/json" \
  -d '{"text":"mars crater with dark dunes"}'
```

Response body:

```json
{
  "dim": 512,
  "vector": [0.0123, -0.0456, 0.0789]
}
```

The real response contains 512 float values in `vector`.

Validation:

- Empty or whitespace-only text returns HTTP `400` with detail `Empty text`.
- If the model returns an unexpected shape or dimension, the service returns HTTP `500`.

### `POST /embed/image-bytes`

Creates an embedding for raw image bytes.

The request body must contain the image file bytes directly. The endpoint does not expect JSON or multipart form data.

Example:

```bash
curl -X POST http://127.0.0.1:8000/embed/image-bytes \
  -H "Content-Type: application/octet-stream" \
  --data-binary @image.jpg
```

Response body:

```json
{
  "dim": 512,
  "vector": [0.0123, -0.0456, 0.0789]
}
```

The real response contains 512 float values in `vector`.

Validation:

- Empty request body returns HTTP `400` with detail `Empty image body`.
- Invalid or unsupported image bytes return HTTP `400` with a decoding error.
- If CLIP inference fails, the service returns HTTP `500`.
- If the output vector shape or dimension is unexpected, the service returns HTTP `500`.

## Output format

Both embedding endpoints return the same response structure:

```json
{
  "dim": 512,
  "vector": [0.0]
}
```

Fields:

| Field | Description |
|---|---|
| `dim` | Expected vector dimension. In the current system this is `512`. |
| `vector` | List of float values. The actual list length is 512. |

The service converts vectors to `float32` before returning them.

## Normalization

Text embeddings are generated with:

```python
normalize_embeddings=True
```

Image embeddings are normalized manually with L2 normalization after CLIP inference.

This keeps text and image vectors suitable for similarity search in Qdrant.

## How `data-service` uses it

`data-service` calls this service through its `EmbeddingClient`.

For image ingestion:

```text
POST /embed/image-bytes
Content-Type: application/octet-stream
```

For semantic search:

```text
POST /embed/text
Content-Type: application/json
```

`data-service` currently checks that the returned vector dimension is `512`. If this service is changed to produce a different size, that check must also be changed.

## Logs

The service prints startup information:

```text
Embedding service started. DEVICE=..., CLIP_MODEL_NAME=..., TEXT_MODEL_NAME=..., DIM=...
```

For image requests it also logs:

- received byte size
- decoded image size and mode
- CLIP tensor shape
- raw and final embedding shape

These logs are useful when debugging failed image decoding or dimension mismatches.

## Common checks

Check if the service is running:

```bash
curl http://127.0.0.1:8000/health
```

Check the OpenAPI schema:

```bash
curl http://127.0.0.1:8000/openapi.json
```

Test text embedding:

```bash
curl -X POST http://127.0.0.1:8000/embed/text \
  -H "Content-Type: application/json" \
  -d '{"text":"mars surface"}'
```

Test image embedding:

```bash
curl -X POST http://127.0.0.1:8000/embed/image-bytes \
  -H "Content-Type: application/octet-stream" \
  --data-binary @image.jpg
```

## Notes and limitations

- The service does not persist embeddings. Storage is handled by `data-service` and Qdrant.
- The first request after startup may be slower if models are still being loaded or cached by the environment.
- Model files are downloaded by the Hugging Face libraries if they are not already cached.
- The current Dockerfile exposes port `8000` and starts Uvicorn on port `8000`.
- The image endpoint expects raw bytes, not a JSON body and not a multipart upload.
- The project assumes 512-dimensional vectors in the current configuration.
- Running on CPU works, but image ingestion can be slow for large datasets.

## Troubleshooting

### Startup is slow

This is usually caused by model download or model loading. Check the container logs:

```bash
docker logs mars-embedding-service
```

### `POST /embed/text` returns `400 Empty text`

The `text` field is missing or contains only whitespace.

### `POST /embed/image-bytes` returns `400 Empty image body`

The request body is empty. Use `--data-binary @image.jpg` when testing with `curl`.

### Image decoding fails

The endpoint could not decode the request body as an image. Make sure the file is a valid image format supported by Pillow.

### Unexpected embedding dimension

The loaded model returned a vector size different from `EMBEDDING_DIM`. Use models that return 512-dimensional embeddings, or update the vector size consistently in this service, `data-service`, and Qdrant.

