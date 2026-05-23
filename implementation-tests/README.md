# Implementation Tests

This directory contains black-box tests for the running system. The tests do not start services by themselves. They expect the application stack to already be running and reachable through the URLs defined in `.env` or through the default local addresses used in the test file.

The tests are written with `pytest` and use HTTP requests plus direct checks against PostgreSQL, MinIO, and Qdrant.

## What is tested

The test suite checks the main deployed system from the outside:

- frontend availability
- backend authentication endpoint availability
- data-service search endpoint availability
- embedding-service OpenAPI endpoint availability
- backend analysis endpoint availability
- Qdrant availability
- MinIO availability
- PostgreSQL availability
- semantic search results
- image detail endpoint
- similar image endpoint
- PostgreSQL catalog records
- stored browse objects in MinIO
- Qdrant vector count
- consistency between stored browse objects and indexed vectors
- optional real LLM analysis request

The optional LLM test is disabled by default because it depends on an external provider and valid authentication data.

## Files

```text
implementation-tests/
├── test_system_blackbox.py   # black-box pytest suite
├── requirements.txt          # Python dependencies
├── pytest.ini                # pytest configuration
└── .env                      # local test configuration, not for public commits
```

## Requirements

Python dependencies:

```text
pytest
requests
psycopg2-binary
boto3
python-dotenv
```

Install them from this directory:

```bash
pip install -r requirements.txt
```

A running application stack is also required. Before running the tests, make sure the main services and infrastructure are available:

- frontend-web
- backend-web
- data-service
- embedding-service
- analysis-service
- PostgreSQL
- MinIO
- Qdrant

The catalog must already contain ingested image data. Search, details, similarity, storage, and index consistency tests need existing products, stored browse images, and Qdrant vectors.

## Configuration

The tests read configuration from `.env` using `python-dotenv`. The following variables are supported by the test file:

| Variable | Purpose |
| --- | --- |
| `FRONTEND_URL` | URL of the frontend application. |
| `BACKEND_URL` | URL of backend-web. |
| `DATA_API_URL` | URL of data-service. |
| `EMBEDDING_SERVICE_URL` | URL of embedding-service. |
| `QDRANT_URL` | URL of Qdrant. |
| `MINIO_ENDPOINT` | URL of MinIO. |
| `POSTGRES_DB` | PostgreSQL database name. |
| `POSTGRES_USER` | PostgreSQL user. |
| `POSTGRES_PASSWORD` | PostgreSQL password. |
| `POSTGRES_HOST` | PostgreSQL host. |
| `POSTGRES_PORT` | PostgreSQL port. |
| `MINIO_ROOT_USER` | MinIO access user used by the tests. |
| `MINIO_ROOT_PASSWORD` | MinIO password used by the tests. |
| `QDRANT_COLLECTION` | Qdrant collection checked by the tests. |
| `TEST_PRODUCT_ID` | Existing catalog product used for details and similarity tests. |
| `SEARCH_QUERY` | Query used in semantic search tests. |
| `RUN_LLM_TESTS` | Enables the optional real LLM analysis test when set to `true`. |
| `ANALYSIS_API_URL` | Analysis endpoint used by the optional LLM test. |
| `AUTH_LOGIN_URL` | Login endpoint used to get a JWT token for the optional LLM test. |
| `ANALYSIS_USERNAME` | Username for the optional authenticated analysis request. |
| `ANALYSIS_PASSWORD` | Password for the optional authenticated analysis request. |

Do not commit real passwords or tokens. Keep local credentials in `.env` or in another local environment setup.

## Running the tests

From the `implementation-tests` directory:

```bash
pytest
```

Run one specific test:

```bash
pytest test_system_blackbox.py::test_semantic_search_returns_results
```

Run with more output:

```bash
pytest -v
```

The project already has `pytest.ini` with:

```ini
[pytest]
testpaths = .
python_files = test_*.py
addopts = -v
```

## Optional LLM test

The test `test_llm_analysis_real_request_optional` is skipped unless `RUN_LLM_TESTS=true`.

Enable it only when:

- backend-web and analysis-service are running
- the external LLM provider is configured
- valid login credentials are available for the test user
- `TEST_PRODUCT_ID` points to an existing image

The optional test sends a real analysis request, so it can be slower than the rest of the suite.

## Notes

These tests are intended for checking an already prepared local or deployed environment. They are not unit tests and they are not isolated from external state. If the catalog is empty, if Qdrant was not indexed, or if MinIO does not contain stored browse images, several tests will fail.

The `.venv` and `.pytest_cache` directories are generated locally and are not needed as part of the test source code.
