import csv
import json
import os
from collections import Counter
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

QDRANT_URL = os.getenv("QDRANT_URL_PUBLIC", "http://127.0.0.1:6333").rstrip("/")
QDRANT_COLLECTION = os.getenv("QDRANT_COLLECTION", "atlas_images_v1")

EXPECTED_VECTOR_DIMENSION = int(os.getenv("EXPECTED_VECTOR_DIMENSION", "512"))

RESULTS_JSON_PATH = RESULTS_DIR / "index_consistency.json"
RESULTS_CSV_PATH = RESULTS_DIR / "index_consistency.csv"


def require_env(name, value):
    if not value:
        raise RuntimeError(f"Missing required environment variable: {name}")


def get_postgres_records():
    conn = psycopg2.connect(
        dbname=POSTGRES_DB,
        user=POSTGRES_USER,
        password=POSTGRES_PASSWORD,
        host=POSTGRES_HOST,
        port=POSTGRES_PORT,
    )

    try:
        with conn.cursor() as cur:
            cur.execute("""
                SELECT
                    ap.id,
                    ap.product_id,
                    ap.atlas_mission_name,
                    ap.instrument_id,
                    ap.target_name,
                    so.bucket,
                    so.object_key,
                    so.kind,
                    so.status
                FROM atlas_product ap
                LEFT JOIN stored_object so
                    ON so.atlas_product_id = ap.id
                    AND so.kind = 'BROWSE'
                ORDER BY ap.product_id;
            """)

            rows = cur.fetchall()

            records = []

            for row in rows:
                records.append({
                    "db_id": row[0],
                    "product_id": row[1],
                    "mission": row[2],
                    "instrument": row[3],
                    "target": row[4],
                    "bucket": row[5],
                    "object_key": row[6],
                    "kind": row[7],
                    "status": row[8],
                })

            return records
    finally:
        conn.close()


def make_minio_client():
    return boto3.client(
        "s3",
        endpoint_url=MINIO_ENDPOINT,
        aws_access_key_id=MINIO_ACCESS_KEY,
        aws_secret_access_key=MINIO_SECRET_KEY,
        config=Config(signature_version="s3v4"),
        region_name="us-east-1",
    )


def minio_object_exists(s3, bucket, object_key):
    try:
        s3.head_object(Bucket=bucket, Key=object_key)
        return True
    except Exception:
        return False


def scroll_qdrant_points():
    url = f"{QDRANT_URL}/collections/{QDRANT_COLLECTION}/points/scroll"

    all_points = []
    offset = None

    while True:
        payload = {
            "limit": 256,
            "with_payload": True,
            "with_vector": True,
        }

        if offset is not None:
            payload["offset"] = offset

        response = requests.post(url, json=payload, timeout=120)
        response.raise_for_status()

        data = response.json()["result"]
        points = data.get("points", [])
        all_points.extend(points)

        offset = data.get("next_page_offset")

        if offset is None:
            break

    return all_points


def extract_qdrant_product_id(point):
    payload = point.get("payload") or {}

    for key in ["productId", "product_id", "atlasProductId"]:
        if key in payload and payload[key]:
            return payload[key]

    return None


def extract_vector_dimension(point):
    vector = point.get("vector")

    if isinstance(vector, list):
        return len(vector)

    if isinstance(vector, dict):
        first_vector = next(iter(vector.values()), None)
        if isinstance(first_vector, list):
            return len(first_vector)

    return None


def pass_rate(passed, total):
    if total == 0:
        return None

    return round(passed / total, 4)


def main():
    require_env("POSTGRES_DB", POSTGRES_DB)
    require_env("POSTGRES_USER", POSTGRES_USER)
    require_env("POSTGRES_PASSWORD", POSTGRES_PASSWORD)
    require_env("MINIO_ROOT_USER", MINIO_ACCESS_KEY)
    require_env("MINIO_ROOT_PASSWORD", MINIO_SECRET_KEY)
    require_env("MINIO_BUCKET", MINIO_BUCKET)

    print("Loading PostgreSQL records...")
    postgres_records = get_postgres_records()

    postgres_product_ids = {
        record["product_id"]
        for record in postgres_records
        if record["product_id"]
    }

    stored_browse_records = [
        record
        for record in postgres_records
        if record["kind"] == "BROWSE"
        and record["status"] == "STORED"
        and record["bucket"]
        and record["object_key"]
    ]

    products_without_stored_browse = [
        record["product_id"]
        for record in postgres_records
        if not (
            record["kind"] == "BROWSE"
            and record["status"] == "STORED"
            and record["bucket"]
            and record["object_key"]
        )
    ]

    print("Checking MinIO objects...")
    s3 = make_minio_client()

    missing_minio_objects = []

    for index, record in enumerate(stored_browse_records, start=1):
        exists = minio_object_exists(
            s3,
            record["bucket"],
            record["object_key"],
        )

        if not exists:
            missing_minio_objects.append({
                "product_id": record["product_id"],
                "bucket": record["bucket"],
                "object_key": record["object_key"],
            })

        if index % 100 == 0:
            print(f"  checked {index}/{len(stored_browse_records)} MinIO objects")

    print("Loading Qdrant points...")
    qdrant_points = scroll_qdrant_points()

    qdrant_product_ids = []

    invalid_payload_points = []
    invalid_vector_dimension_points = []

    for point in qdrant_points:
        product_id = extract_qdrant_product_id(point)

        if not product_id:
            invalid_payload_points.append(point.get("id"))
        else:
            qdrant_product_ids.append(product_id)

        vector_dimension = extract_vector_dimension(point)

        if vector_dimension != EXPECTED_VECTOR_DIMENSION:
            invalid_vector_dimension_points.append({
                "point_id": point.get("id"),
                "product_id": product_id,
                "vector_dimension": vector_dimension,
            })

    qdrant_product_id_counts = Counter(qdrant_product_ids)

    duplicate_qdrant_product_ids = [
        {
            "product_id": product_id,
            "count": count,
        }
        for product_id, count in qdrant_product_id_counts.items()
        if count > 1
    ]

    qdrant_product_id_set = set(qdrant_product_ids)

    postgres_missing_qdrant = sorted(
        postgres_product_ids - qdrant_product_id_set
    )

    qdrant_orphan_product_ids = sorted(
        qdrant_product_id_set - postgres_product_ids
    )

    postgres_to_minio_passed = (
        len(stored_browse_records) - len(missing_minio_objects)
    )

    postgres_to_qdrant_passed = (
        len(postgres_product_ids) - len(postgres_missing_qdrant)
    )

    qdrant_to_postgres_passed = (
        len(qdrant_product_id_set) - len(qdrant_orphan_product_ids)
    )

    vector_dimension_passed = (
        len(qdrant_points) - len(invalid_vector_dimension_points)
    )

    checks = [
        {
            "check": "postgres_products_have_stored_browse",
            "total": len(postgres_records),
            "passed": len(postgres_records) - len(products_without_stored_browse),
            "failed": len(products_without_stored_browse),
            "pass_rate": pass_rate(
                len(postgres_records) - len(products_without_stored_browse),
                len(postgres_records),
            ),
        },
        {
            "check": "postgres_stored_browse_exists_in_minio",
            "total": len(stored_browse_records),
            "passed": postgres_to_minio_passed,
            "failed": len(missing_minio_objects),
            "pass_rate": pass_rate(
                postgres_to_minio_passed,
                len(stored_browse_records),
            ),
        },
        {
            "check": "postgres_products_have_qdrant_vector",
            "total": len(postgres_product_ids),
            "passed": postgres_to_qdrant_passed,
            "failed": len(postgres_missing_qdrant),
            "pass_rate": pass_rate(
                postgres_to_qdrant_passed,
                len(postgres_product_ids),
            ),
        },
        {
            "check": "qdrant_vectors_have_postgres_product",
            "total": len(qdrant_product_id_set),
            "passed": qdrant_to_postgres_passed,
            "failed": len(qdrant_orphan_product_ids),
            "pass_rate": pass_rate(
                qdrant_to_postgres_passed,
                len(qdrant_product_id_set),
            ),
        },
        {
            "check": "qdrant_vector_dimension",
            "total": len(qdrant_points),
            "passed": vector_dimension_passed,
            "failed": len(invalid_vector_dimension_points),
            "pass_rate": pass_rate(
                vector_dimension_passed,
                len(qdrant_points),
            ),
        },
        {
            "check": "qdrant_duplicate_product_ids",
            "total": len(qdrant_product_id_counts),
            "passed": len(qdrant_product_id_counts) - len(duplicate_qdrant_product_ids),
            "failed": len(duplicate_qdrant_product_ids),
            "pass_rate": pass_rate(
                len(qdrant_product_id_counts) - len(duplicate_qdrant_product_ids),
                len(qdrant_product_id_counts),
            ),
        },
    ]

    summary = {
        "created_at_utc": datetime.now(timezone.utc).isoformat(),
        "dataset": {
            "postgres_products": len(postgres_records),
            "postgres_product_ids": len(postgres_product_ids),
            "stored_browse_records": len(stored_browse_records),
            "qdrant_points": len(qdrant_points),
            "qdrant_unique_product_ids": len(qdrant_product_id_set),
            "expected_vector_dimension": EXPECTED_VECTOR_DIMENSION,
            "qdrant_collection": QDRANT_COLLECTION,
            "minio_bucket": MINIO_BUCKET,
        },
        "checks": checks,
        "details": {
            "products_without_stored_browse": products_without_stored_browse,
            "missing_minio_objects": missing_minio_objects,
            "postgres_missing_qdrant": postgres_missing_qdrant,
            "qdrant_orphan_product_ids": qdrant_orphan_product_ids,
            "invalid_payload_points": invalid_payload_points,
            "invalid_vector_dimension_points": invalid_vector_dimension_points,
            "duplicate_qdrant_product_ids": duplicate_qdrant_product_ids,
        },
    }

    with RESULTS_JSON_PATH.open("w", encoding="utf-8") as f:
        json.dump(summary, f, indent=2, ensure_ascii=False)

    with RESULTS_CSV_PATH.open("w", encoding="utf-8", newline="") as f:
        fieldnames = [
            "check",
            "total",
            "passed",
            "failed",
            "pass_rate",
        ]

        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(checks)

    print("\nSummary:")
    print(json.dumps(summary["dataset"], indent=2, ensure_ascii=False))

    print("\nChecks:")
    for check in checks:
        print(
            f"{check['check']}: "
            f"{check['passed']}/{check['total']} "
            f"passed, failed={check['failed']}, "
            f"pass_rate={check['pass_rate']}"
        )

    print()
    print(f"CSV saved to:  {RESULTS_CSV_PATH}")
    print(f"JSON saved to: {RESULTS_JSON_PATH}")


if __name__ == "__main__":
    main()