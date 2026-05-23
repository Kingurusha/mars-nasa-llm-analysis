import os

import boto3
import psycopg2
import pytest
import requests
from botocore.client import Config
from dotenv import load_dotenv


load_dotenv()


FRONTEND_URL = os.getenv("FRONTEND_URL", "http://127.0.0.1:3000").rstrip("/")
BACKEND_URL = os.getenv("BACKEND_URL", "http://127.0.0.1:8081").rstrip("/")
DATA_API_URL = os.getenv("DATA_API_URL", "http://127.0.0.1:8083").rstrip("/")
EMBEDDING_SERVICE_URL = os.getenv("EMBEDDING_SERVICE_URL", "http://127.0.0.1:8000").rstrip("/")
QDRANT_URL = os.getenv("QDRANT_URL", "http://127.0.0.1:6333").rstrip("/")
MINIO_ENDPOINT = os.getenv("MINIO_ENDPOINT", "http://127.0.0.1:9000").rstrip("/")

POSTGRES_DB = os.getenv("POSTGRES_DB")
POSTGRES_USER = os.getenv("POSTGRES_USER")
POSTGRES_PASSWORD = os.getenv("POSTGRES_PASSWORD")
POSTGRES_HOST = os.getenv("POSTGRES_HOST", "127.0.0.1")
POSTGRES_PORT = int(os.getenv("POSTGRES_PORT", "5432"))

MINIO_ROOT_USER = os.getenv("MINIO_ROOT_USER")
MINIO_ROOT_PASSWORD = os.getenv("MINIO_ROOT_PASSWORD")

QDRANT_COLLECTION = os.getenv("QDRANT_COLLECTION", "atlas_images_v1")

TEST_PRODUCT_ID = os.getenv("TEST_PRODUCT_ID", "ESP_044177_1780_RED")
SEARCH_QUERY = os.getenv("SEARCH_QUERY", "large impact crater on Mars surface")

RUN_LLM_TESTS = os.getenv("RUN_LLM_TESTS", "false").lower() == "true"
ANALYSIS_API_URL = os.getenv("ANALYSIS_API_URL", f"{BACKEND_URL}/api/v1/analysis")
AUTH_LOGIN_URL = os.getenv("AUTH_LOGIN_URL", f"{BACKEND_URL}/api/auth/login")
ANALYSIS_USERNAME = os.getenv("ANALYSIS_USERNAME")
ANALYSIS_PASSWORD = os.getenv("ANALYSIS_PASSWORD")


def extract_items(response_json):
    if isinstance(response_json, list):
        return response_json

    if isinstance(response_json, dict):
        for key in ["items", "results", "content", "images", "data"]:
            value = response_json.get(key)
            if isinstance(value, list):
                return value

    raise AssertionError(f"Could not extract item list from response: {response_json}")


def extract_product_id(item):
    if not isinstance(item, dict):
        raise AssertionError(f"Expected dictionary item, got: {item}")

    for key in ["productId", "product_id", "id", "atlasProductId"]:
        value = item.get(key)
        if value:
            return value

    product = item.get("product")
    if isinstance(product, dict):
        for key in ["productId", "product_id", "id", "atlasProductId"]:
            value = product.get(key)
            if value:
                return value

    raise AssertionError(f"Could not extract product id from item: {item}")


def postgres_connection():
    assert POSTGRES_DB, "POSTGRES_DB is not set"
    assert POSTGRES_USER, "POSTGRES_USER is not set"
    assert POSTGRES_PASSWORD, "POSTGRES_PASSWORD is not set"

    return psycopg2.connect(
        dbname=POSTGRES_DB,
        user=POSTGRES_USER,
        password=POSTGRES_PASSWORD,
        host=POSTGRES_HOST,
        port=POSTGRES_PORT,
    )


def minio_client():
    assert MINIO_ROOT_USER, "MINIO_ROOT_USER is not set"
    assert MINIO_ROOT_PASSWORD, "MINIO_ROOT_PASSWORD is not set"

    return boto3.client(
        "s3",
        endpoint_url=MINIO_ENDPOINT,
        aws_access_key_id=MINIO_ROOT_USER,
        aws_secret_access_key=MINIO_ROOT_PASSWORD,
        config=Config(
            signature_version="s3v4",
            connect_timeout=5,
            read_timeout=20,
            retries={"max_attempts": 2},
        ),
        region_name="us-east-1",
    )


def get_postgres_counts():
    with postgres_connection() as conn:
        with conn.cursor() as cur:
            cur.execute("SELECT COUNT(*) FROM atlas_product;")
            products = cur.fetchone()[0]

            cur.execute("""
                SELECT COUNT(*)
                FROM stored_object
                WHERE kind = 'BROWSE'
                  AND status = 'STORED';
            """)
            stored_browse = cur.fetchone()[0]

    return products, stored_browse


def get_one_stored_browse_object_from_postgres():
    with postgres_connection() as conn:
        with conn.cursor() as cur:
            cur.execute("""
                SELECT bucket, object_key
                FROM stored_object
                WHERE kind = 'BROWSE'
                  AND status = 'STORED'
                  AND bucket IS NOT NULL
                  AND object_key IS NOT NULL
                LIMIT 1;
            """)
            row = cur.fetchone()

    assert row is not None, "No stored browse object found in PostgreSQL"
    return row[0], row[1]


def minio_object_exists(bucket, object_key):
    response = minio_client().head_object(Bucket=bucket, Key=object_key)
    assert response["ResponseMetadata"]["HTTPStatusCode"] == 200


def get_qdrant_vector_count():
    response = requests.post(
        f"{QDRANT_URL}/collections/{QDRANT_COLLECTION}/points/count",
        json={"exact": True},
        timeout=30,
    )

    assert response.status_code == 200
    return response.json()["result"]["count"]


def get_auth_token():
    assert ANALYSIS_USERNAME, "ANALYSIS_USERNAME is not set"
    assert ANALYSIS_PASSWORD, "ANALYSIS_PASSWORD is not set"

    response = requests.post(
        AUTH_LOGIN_URL,
        json={
            "username": ANALYSIS_USERNAME,
            "password": ANALYSIS_PASSWORD,
        },
        timeout=30,
    )

    assert response.status_code == 200

    data = response.json()
    assert "token" in data

    return data["token"]


# ---------------------------------------------------------------------
# Service availability
# ---------------------------------------------------------------------

def test_frontend_is_reachable():
    response = requests.get(FRONTEND_URL, timeout=10)

    assert response.status_code == 200


def test_backend_auth_endpoint_is_reachable():
    response = requests.post(
        f"{BACKEND_URL}/api/auth/login",
        json={
            "username": "invalid-user",
            "password": "invalid-password",
        },
        timeout=10,
    )

    assert response.status_code in [400, 401, 403]


def test_data_service_search_endpoint_is_reachable():
    response = requests.post(
        f"{DATA_API_URL}/api/images/search",
        json={
            "query": SEARCH_QUERY,
            "limit": 1,
        },
        timeout=30,
    )

    assert response.status_code == 200


def test_embedding_service_openapi_is_reachable():
    response = requests.get(
        f"{EMBEDDING_SERVICE_URL}/openapi.json",
        timeout=10,
    )

    assert response.status_code == 200


def test_backend_analysis_endpoint_is_available():
    response = requests.post(
        ANALYSIS_API_URL,
        json={
            "imageId": TEST_PRODUCT_ID,
            "prompt": "Describe this image briefly.",
        },
        timeout=30,
    )

    assert response.status_code in [400, 401, 403]


def test_qdrant_is_reachable():
    response = requests.get(
        f"{QDRANT_URL}/collections",
        timeout=10,
    )

    assert response.status_code == 200
    assert "result" in response.json()


def test_minio_is_reachable():
    response = requests.get(
        f"{MINIO_ENDPOINT}/minio/health/live",
        timeout=10,
    )

    assert response.status_code == 200


def test_postgres_is_reachable():
    with postgres_connection() as conn:
        with conn.cursor() as cur:
            cur.execute("SELECT 1;")
            assert cur.fetchone()[0] == 1


# ---------------------------------------------------------------------
# Catalog API
# ---------------------------------------------------------------------

def test_semantic_search_returns_results():
    response = requests.post(
        f"{DATA_API_URL}/api/images/search",
        json={
            "query": SEARCH_QUERY,
            "limit": 10,
        },
        timeout=60,
    )

    assert response.status_code == 200

    items = extract_items(response.json())
    assert len(items) > 0

    product_id = extract_product_id(items[0])
    assert isinstance(product_id, str)
    assert len(product_id) > 0


def test_semantic_search_result_has_expected_fields():
    response = requests.post(
        f"{DATA_API_URL}/api/images/search",
        json={
            "query": SEARCH_QUERY,
            "limit": 10,
        },
        timeout=60,
    )

    assert response.status_code == 200

    items = extract_items(response.json())
    assert len(items) > 0

    item = items[0]

    assert extract_product_id(item)
    assert "bucket" in item
    assert "mission" in item
    assert "instrument" in item
    assert "objectKey" in item or "object_key" in item


def test_metadata_search_returns_results():
    response = requests.post(
        f"{DATA_API_URL}/api/images/search",
        json={
            "limit": 10,
        },
        timeout=60,
    )

    assert response.status_code == 200

    items = extract_items(response.json())
    assert len(items) > 0


def test_image_details_existing_product():
    response = requests.get(
        f"{DATA_API_URL}/api/images/{TEST_PRODUCT_ID}",
        timeout=30,
    )

    assert response.status_code == 200
    assert TEST_PRODUCT_ID in str(response.json())


def test_image_details_invalid_product_returns_controlled_error():
    response = requests.get(
        f"{DATA_API_URL}/api/images/INVALID_PRODUCT_ID_FOR_TESTING",
        timeout=30,
    )

    assert response.status_code in [400, 404]


# ---------------------------------------------------------------------
# Similarity API
# ---------------------------------------------------------------------

def test_similar_images_returns_results():
    response = requests.get(
        f"{DATA_API_URL}/api/images/{TEST_PRODUCT_ID}/similar?limit=5",
        timeout=60,
    )

    assert response.status_code == 200

    items = extract_items(response.json())
    assert len(items) > 0


def test_similar_images_respects_limit():
    limit = 5

    response = requests.get(
        f"{DATA_API_URL}/api/images/{TEST_PRODUCT_ID}/similar?limit={limit}",
        timeout=60,
    )

    assert response.status_code == 200

    items = extract_items(response.json())
    assert len(items) <= limit


def test_similar_images_have_product_ids():
    response = requests.get(
        f"{DATA_API_URL}/api/images/{TEST_PRODUCT_ID}/similar?limit=5",
        timeout=60,
    )

    assert response.status_code == 200

    items = extract_items(response.json())
    assert len(items) > 0

    for item in items:
        product_id = extract_product_id(item)
        assert isinstance(product_id, str)
        assert len(product_id) > 0


def test_similar_images_exclude_anchor_product():
    response = requests.get(
        f"{DATA_API_URL}/api/images/{TEST_PRODUCT_ID}/similar?limit=5",
        timeout=60,
    )

    assert response.status_code == 200

    items = extract_items(response.json())
    product_ids = [extract_product_id(item) for item in items]

    assert TEST_PRODUCT_ID not in product_ids


def test_similar_images_invalid_product_returns_controlled_error():
    response = requests.get(
        f"{DATA_API_URL}/api/images/INVALID_PRODUCT_ID_FOR_TESTING/similar?limit=5",
        timeout=60,
    )

    assert response.status_code in [400, 404]


# ---------------------------------------------------------------------
# Storage and index checks
# ---------------------------------------------------------------------

def test_postgres_contains_products():
    products, _ = get_postgres_counts()

    assert products > 0


def test_postgres_contains_stored_browse_objects():
    _, stored_browse = get_postgres_counts()

    assert stored_browse > 0


def test_minio_contains_known_stored_object():
    bucket, object_key = get_one_stored_browse_object_from_postgres()

    minio_object_exists(bucket, object_key)


def test_qdrant_contains_vectors():
    vector_count = get_qdrant_vector_count()

    assert vector_count > 0


def test_stored_browse_count_matches_qdrant_count():
    _, stored_browse = get_postgres_counts()
    qdrant_count = get_qdrant_vector_count()

    assert stored_browse == qdrant_count


# ---------------------------------------------------------------------
# Optional LLM analysis
# ---------------------------------------------------------------------

@pytest.mark.skipif(
    not RUN_LLM_TESTS,
    reason="LLM test is disabled because it depends on an external provider.",
)
def test_llm_analysis_real_request_optional():
    token = get_auth_token()

    response = requests.post(
        ANALYSIS_API_URL,
        headers={
            "Authorization": f"Bearer {token}",
        },
        json={
            "imageId": TEST_PRODUCT_ID,
            "prompt": "Describe this image briefly.",
        },
        timeout=180,
    )

    assert response.status_code in [200, 201]

    data = response.json()
    assert "answer" in data or "analysis" in str(data).lower()