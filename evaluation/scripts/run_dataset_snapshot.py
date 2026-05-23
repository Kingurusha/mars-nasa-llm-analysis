import json
import os
from datetime import datetime, timezone
from pathlib import Path

import boto3
import psycopg2
import requests
from botocore.client import Config
from dotenv import load_dotenv


EVALUATION_DIR = Path(__file__).resolve().parents[1]
RESULTS_DIR = EVALUATION_DIR / "results"
RESULTS_DIR.mkdir(parents=True, exist_ok=True)

load_dotenv(EVALUATION_DIR / ".env")


POSTGRES_DB = os.getenv("POSTGRES_DB")
POSTGRES_USER = os.getenv("POSTGRES_USER")
POSTGRES_PASSWORD = os.getenv("POSTGRES_PASSWORD")
POSTGRES_HOST = os.getenv("POSTGRES_HOST", "127.0.0.1")
POSTGRES_PORT = int(os.getenv("POSTGRES_PORT", "5432"))

MINIO_ENDPOINT = os.getenv("MINIO_ENDPOINT_PUBLIC", "http://127.0.0.1:9000")
MINIO_ACCESS_KEY = os.getenv("MINIO_ROOT_USER")
MINIO_SECRET_KEY = os.getenv("MINIO_ROOT_PASSWORD")
MINIO_BUCKET = os.getenv("MINIO_BUCKET")

QDRANT_URL = os.getenv("QDRANT_URL_PUBLIC", "http://127.0.0.1:6333")
QDRANT_COLLECTION = os.getenv("QDRANT_COLLECTION", "atlas_images_v1")


def require_env(name, value):
    if not value:
        raise RuntimeError(f"Missing required environment variable: {name}")


def fetch_postgres_snapshot():
    conn = psycopg2.connect(
        dbname=POSTGRES_DB,
        user=POSTGRES_USER,
        password=POSTGRES_PASSWORD,
        host=POSTGRES_HOST,
        port=POSTGRES_PORT,
    )

    try:
        with conn.cursor() as cur:
            cur.execute("SELECT COUNT(*) FROM atlas_product;")
            total_products = cur.fetchone()[0]

            cur.execute("""
                SELECT COUNT(*)
                FROM stored_object
                WHERE kind = 'BROWSE'
                  AND status = 'STORED';
            """)
            stored_browse_objects = cur.fetchone()[0]

            cur.execute("""
                SELECT COUNT(DISTINCT ap.product_id)
                FROM atlas_product ap
                JOIN stored_object so ON so.atlas_product_id = ap.id
                WHERE so.kind = 'BROWSE'
                  AND so.status = 'STORED';
            """)
            products_with_stored_browse = cur.fetchone()[0]

            cur.execute("""
                SELECT atlas_mission_name, COUNT(*)
                FROM atlas_product
                GROUP BY atlas_mission_name
                ORDER BY COUNT(*) DESC;
            """)
            missions = [{"mission": row[0], "count": row[1]} for row in cur.fetchall()]

            cur.execute("""
                SELECT instrument_id, COUNT(*)
                FROM atlas_product
                GROUP BY instrument_id
                ORDER BY COUNT(*) DESC;
            """)
            instruments = [{"instrument": row[0], "count": row[1]} for row in cur.fetchall()]

            cur.execute("""
                SELECT target_name, COUNT(*)
                FROM atlas_product
                GROUP BY target_name
                ORDER BY COUNT(*) DESC;
            """)
            targets = [{"target": row[0], "count": row[1]} for row in cur.fetchall()]

            return {
                "total_products": total_products,
                "stored_browse_objects": stored_browse_objects,
                "products_with_stored_browse": products_with_stored_browse,
                "missions": missions,
                "instruments": instruments,
                "targets": targets,
            }
    finally:
        conn.close()


def fetch_minio_snapshot():
    s3 = boto3.client(
        "s3",
        endpoint_url=MINIO_ENDPOINT,
        aws_access_key_id=MINIO_ACCESS_KEY,
        aws_secret_access_key=MINIO_SECRET_KEY,
        config=Config(signature_version="s3v4"),
        region_name="us-east-1",
    )

    total_objects = 0
    total_size_bytes = 0

    paginator = s3.get_paginator("list_objects_v2")
    for page in paginator.paginate(Bucket=MINIO_BUCKET):
        for obj in page.get("Contents", []):
            total_objects += 1
            total_size_bytes += obj.get("Size", 0)

    return {
        "bucket": MINIO_BUCKET,
        "total_objects": total_objects,
        "total_size_bytes": total_size_bytes,
        "total_size_mb": round(total_size_bytes / 1024 / 1024, 2),
    }


def fetch_qdrant_snapshot():
    collection_info_url = f"{QDRANT_URL}/collections/{QDRANT_COLLECTION}"
    count_url = f"{QDRANT_URL}/collections/{QDRANT_COLLECTION}/points/count"

    info_response = requests.get(collection_info_url, timeout=10)
    info_response.raise_for_status()
    collection_info = info_response.json()["result"]

    count_response = requests.post(
        count_url,
        json={"exact": True},
        timeout=30,
    )
    count_response.raise_for_status()
    vectors_count = count_response.json()["result"]["count"]

    embedding_dimension = None

    try:
        vectors_config = collection_info["config"]["params"]["vectors"]

        if isinstance(vectors_config, dict) and "size" in vectors_config:
            embedding_dimension = vectors_config["size"]
        elif isinstance(vectors_config, dict):
            first_vector_config = next(iter(vectors_config.values()))
            embedding_dimension = first_vector_config.get("size")
    except Exception:
        embedding_dimension = None

    return {
        "collection": QDRANT_COLLECTION,
        "vectors_count": vectors_count,
        "embedding_dimension": embedding_dimension,
        "status": collection_info.get("status"),
    }


def main():
    require_env("POSTGRES_DB", POSTGRES_DB)
    require_env("POSTGRES_USER", POSTGRES_USER)
    require_env("POSTGRES_PASSWORD", POSTGRES_PASSWORD)
    require_env("MINIO_ROOT_USER", MINIO_ACCESS_KEY)
    require_env("MINIO_ROOT_PASSWORD", MINIO_SECRET_KEY)
    require_env("MINIO_BUCKET", MINIO_BUCKET)

    postgres_snapshot = fetch_postgres_snapshot()
    minio_snapshot = fetch_minio_snapshot()
    qdrant_snapshot = fetch_qdrant_snapshot()

    consistency_summary = {
        "postgres_products_equal_stored_browse": (
            postgres_snapshot["total_products"]
            == postgres_snapshot["stored_browse_objects"]
        ),
        "postgres_products_equal_qdrant_vectors": (
            postgres_snapshot["total_products"]
            == qdrant_snapshot["vectors_count"]
        ),
        "stored_browse_equal_qdrant_vectors": (
            postgres_snapshot["stored_browse_objects"]
            == qdrant_snapshot["vectors_count"]
        ),
    }

    snapshot = {
        "snapshot_name": "local_evaluation_snapshot",
        "created_at_utc": datetime.now(timezone.utc).isoformat(),
        "dataset_fixed_for_evaluation": True,
        "postgres": postgres_snapshot,
        "minio": minio_snapshot,
        "qdrant": qdrant_snapshot,
        "consistency_summary": consistency_summary,
        "notes": (
            "This snapshot was created after ingestion and before running "
            "retrieval, latency, similarity, and consistency benchmarks."
        ),
    }

    output_path = RESULTS_DIR / "dataset_snapshot.json"

    with output_path.open("w", encoding="utf-8") as f:
        json.dump(snapshot, f, indent=2, ensure_ascii=False)

    print(f"Dataset snapshot saved to: {output_path}")
    print(json.dumps(snapshot, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()