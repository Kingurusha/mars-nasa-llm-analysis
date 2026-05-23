import csv
import json
import os
import random
import time
from pathlib import Path
from statistics import mean, median

import requests
from dotenv import load_dotenv


EVALUATION_DIR = Path(__file__).resolve().parents[1]
RESULTS_DIR = EVALUATION_DIR / "results"
RESULTS_DIR.mkdir(parents=True, exist_ok=True)

load_dotenv(EVALUATION_DIR / ".env")

SEARCH_API_URL = os.getenv(
    "SEARCH_API_URL",
    "http://127.0.0.1:8083/api/images/search",
)

DATA_API_BASE_URL = os.getenv(
    "DATA_API_BASE_URL",
    "http://127.0.0.1:8083",
).rstrip("/")

WARMUP_RUNS = int(os.getenv("LATENCY_WARMUP_RUNS", "10"))
MEASURED_RUNS = int(os.getenv("LATENCY_MEASURED_RUNS", "100"))
TEST_PRODUCT_ID = os.getenv("LATENCY_TEST_PRODUCT_ID", "ESP_044177_1780_RED")

BENCHMARK_QUERIES_PATH = EVALUATION_DIR / "benchmark_queries.json"
RESULTS_CSV_PATH = RESULTS_DIR / "latency_results.csv"
RESULTS_JSON_PATH = RESULTS_DIR / "latency_results.json"


def percentile(values, percentile_value):
    if not values:
        return None

    sorted_values = sorted(values)
    index = int(round((percentile_value / 100) * (len(sorted_values) - 1)))
    return sorted_values[index]


def time_request(method, url, **kwargs):
    started = time.perf_counter()

    try:
        response = requests.request(method, url, timeout=120, **kwargs)
        elapsed_ms = (time.perf_counter() - started) * 1000
        return {
            "ok": 200 <= response.status_code < 400,
            "status_code": response.status_code,
            "elapsed_ms": elapsed_ms,
            "error": None if response.status_code < 400 else response.text[:300],
        }
    except Exception as exc:
        elapsed_ms = (time.perf_counter() - started) * 1000
        return {
            "ok": False,
            "status_code": None,
            "elapsed_ms": elapsed_ms,
            "error": str(exc),
        }


def load_queries():
    with BENCHMARK_QUERIES_PATH.open("r", encoding="utf-8") as f:
        benchmark = json.load(f)

    queries = [item["query"] for item in benchmark]
    if not queries:
        raise RuntimeError("benchmark_queries.json does not contain any queries")

    return queries


def make_operations(queries):
    return [
        {
            "name": "semantic_search_top10",
            "method": "POST",
            "url": SEARCH_API_URL,
            "make_kwargs": lambda: {
                "json": {
                    "query": random.choice(queries),
                    "limit": 10,
                }
            },
        },
        {
            "name": "similar_images_top5",
            "method": "GET",
            "url": f"{DATA_API_BASE_URL}/api/images/{TEST_PRODUCT_ID}/similar?limit=5",
            "make_kwargs": lambda: {},
        },
        {
            "name": "metadata_search_top10",
            "method": "POST",
            "url": SEARCH_API_URL,
            "make_kwargs": lambda: {
                "json": {
                    "limit": 10,
                }
            },
        },
        {
            "name": "image_details",
            "method": "GET",
            "url": f"{DATA_API_BASE_URL}/api/images/{TEST_PRODUCT_ID}",
            "make_kwargs": lambda: {},
        },
    ]


def run_operation(operation):
    name = operation["name"]
    method = operation["method"]
    url = operation["url"]

    print(f"\nRunning {name}")
    print(f"Warm-up runs: {WARMUP_RUNS}")
    print(f"Measured runs: {MEASURED_RUNS}")

    for _ in range(WARMUP_RUNS):
        time_request(method, url, **operation["make_kwargs"]())

    measurements = []

    for i in range(MEASURED_RUNS):
        result = time_request(method, url, **operation["make_kwargs"]())
        measurements.append(result)

        if (i + 1) % 20 == 0:
            print(f"  completed {i + 1}/{MEASURED_RUNS}")

    successful = [m["elapsed_ms"] for m in measurements if m["ok"]]
    failed = [m for m in measurements if not m["ok"]]

    if not successful:
        summary = {
            "operation": name,
            "runs": MEASURED_RUNS,
            "success_count": 0,
            "failure_count": len(failed),
            "success_rate": 0.0,
            "mean_ms": None,
            "median_ms": None,
            "p95_ms": None,
            "min_ms": None,
            "max_ms": None,
        }
    else:
        summary = {
            "operation": name,
            "runs": MEASURED_RUNS,
            "success_count": len(successful),
            "failure_count": len(failed),
            "success_rate": round(len(successful) / MEASURED_RUNS, 4),
            "mean_ms": round(mean(successful), 2),
            "median_ms": round(median(successful), 2),
            "p95_ms": round(percentile(successful, 95), 2),
            "min_ms": round(min(successful), 2),
            "max_ms": round(max(successful), 2),
        }

    print(
        f"{name}: "
        f"mean={summary['mean_ms']} ms, "
        f"median={summary['median_ms']} ms, "
        f"p95={summary['p95_ms']} ms, "
        f"success_rate={summary['success_rate']}"
    )

    return {
        "summary": summary,
        "measurements": measurements,
    }


def main():
    queries = load_queries()
    operations = make_operations(queries)

    all_results = []

    for operation in operations:
        result = run_operation(operation)
        all_results.append(result)

    csv_rows = [item["summary"] for item in all_results]

    fieldnames = [
        "operation",
        "runs",
        "success_count",
        "failure_count",
        "success_rate",
        "mean_ms",
        "median_ms",
        "p95_ms",
        "min_ms",
        "max_ms",
    ]

    with RESULTS_CSV_PATH.open("w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(csv_rows)

    with RESULTS_JSON_PATH.open("w", encoding="utf-8") as f:
        json.dump(
            {
                "warmup_runs": WARMUP_RUNS,
                "measured_runs": MEASURED_RUNS,
                "test_product_id": TEST_PRODUCT_ID,
                "results": all_results,
            },
            f,
            indent=2,
            ensure_ascii=False,
        )

    print()
    print(f"CSV saved to:  {RESULTS_CSV_PATH}")
    print(f"JSON saved to: {RESULTS_JSON_PATH}")


if __name__ == "__main__":
    main()