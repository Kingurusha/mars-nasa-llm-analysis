import csv
import json
import os
import time
from pathlib import Path
from statistics import mean, median

import requests
from dotenv import load_dotenv


EVALUATION_DIR = Path(__file__).resolve().parents[1]
RESULTS_DIR = EVALUATION_DIR / "results"
RESULTS_DIR.mkdir(parents=True, exist_ok=True)

load_dotenv(EVALUATION_DIR / ".env")

ANALYSIS_API_URL = os.getenv(
    "ANALYSIS_API_URL",
    "http://127.0.0.1:8081/api/v1/analysis",
)

AUTH_LOGIN_URL = os.getenv(
    "AUTH_LOGIN_URL",
    "http://127.0.0.1:8081/api/auth/login",
)

ANALYSIS_USERNAME = os.getenv("ANALYSIS_USERNAME")
ANALYSIS_PASSWORD = os.getenv("ANALYSIS_PASSWORD")
ANALYSIS_AUTH_TOKEN = os.getenv("ANALYSIS_AUTH_TOKEN")

WARMUP_RUNS = int(os.getenv("ANALYSIS_WARMUP_RUNS", "1"))
MEASURED_RUNS = int(os.getenv("ANALYSIS_MEASURED_RUNS", "10"))

BENCHMARK_PATH = EVALUATION_DIR / "benchmark_analysis.json"
RESULTS_CSV_PATH = RESULTS_DIR / "analysis_latency_results.csv"
RESULTS_JSON_PATH = RESULTS_DIR / "analysis_latency_results.json"


def percentile(values, percentile_value):
    if not values:
        return None

    sorted_values = sorted(values)
    index = int(round((percentile_value / 100) * (len(sorted_values) - 1)))
    return sorted_values[index]


def get_auth_token():
    if ANALYSIS_AUTH_TOKEN:
        return ANALYSIS_AUTH_TOKEN

    if not ANALYSIS_USERNAME or not ANALYSIS_PASSWORD:
        raise RuntimeError(
            "Set ANALYSIS_AUTH_TOKEN or ANALYSIS_USERNAME/ANALYSIS_PASSWORD in evaluation/.env"
        )

    response = requests.post(
        AUTH_LOGIN_URL,
        json={
            "username": ANALYSIS_USERNAME,
            "password": ANALYSIS_PASSWORD,
        },
        timeout=30,
    )

    if response.status_code >= 400:
        raise RuntimeError(
            f"Login failed: HTTP {response.status_code}: {response.text}"
        )

    data = response.json()

    token = data.get("token")
    if not token:
        raise RuntimeError(f"Login response does not contain token: {data}")

    return token


def time_analysis_request(case, token):
    headers = {
        "Authorization": f"Bearer {token}",
        "Content-Type": "application/json",
        "Accept": "application/json",
    }

    payload = {
        "imageId": case["image_id"],
        "prompt": case["prompt"],
    }

    started = time.perf_counter()

    try:
        response = requests.post(
            ANALYSIS_API_URL,
            headers=headers,
            json=payload,
            timeout=180,
        )

        elapsed_ms = (time.perf_counter() - started) * 1000

        ok = 200 <= response.status_code < 400

        response_json = None
        response_text = None

        try:
            response_json = response.json()
        except Exception:
            response_text = response.text[:500]

        return {
            "case_id": case["id"],
            "image_id": case["image_id"],
            "prompt": case["prompt"],
            "ok": ok,
            "status_code": response.status_code,
            "elapsed_ms": elapsed_ms,
            "response_time_ms_from_api": (
                response_json.get("responseTimeMs")
                if isinstance(response_json, dict)
                else None
            ),
            "record_id": (
                response_json.get("id")
                if isinstance(response_json, dict)
                else None
            ),
            "model": (
                response_json.get("model")
                if isinstance(response_json, dict)
                else None
            ),
            "answer_length_chars": (
                len(response_json.get("answer", ""))
                if isinstance(response_json, dict)
                else None
            ),
            "error": None if ok else (response_text or str(response_json))[:500],
        }

    except Exception as exc:
        elapsed_ms = (time.perf_counter() - started) * 1000

        return {
            "case_id": case["id"],
            "image_id": case["image_id"],
            "prompt": case["prompt"],
            "ok": False,
            "status_code": None,
            "elapsed_ms": elapsed_ms,
            "response_time_ms_from_api": None,
            "record_id": None,
            "model": None,
            "answer_length_chars": None,
            "error": str(exc),
        }


def summarize(measurements):
    successful = [m for m in measurements if m["ok"]]
    failed = [m for m in measurements if not m["ok"]]
    successful_times = [m["elapsed_ms"] for m in successful]

    if not successful_times:
        return {
            "operation": "llm_image_analysis",
            "runs": len(measurements),
            "success_count": 0,
            "failure_count": len(failed),
            "success_rate": 0.0,
            "mean_ms": None,
            "median_ms": None,
            "p95_ms": None,
            "min_ms": None,
            "max_ms": None,
            "mean_answer_length_chars": None,
        }

    answer_lengths = [
        m["answer_length_chars"]
        for m in successful
        if m["answer_length_chars"] is not None
    ]

    return {
        "operation": "llm_image_analysis",
        "runs": len(measurements),
        "success_count": len(successful),
        "failure_count": len(failed),
        "success_rate": round(len(successful) / len(measurements), 4),
        "mean_ms": round(mean(successful_times), 2),
        "median_ms": round(median(successful_times), 2),
        "p95_ms": round(percentile(successful_times, 95), 2),
        "min_ms": round(min(successful_times), 2),
        "max_ms": round(max(successful_times), 2),
        "mean_answer_length_chars": (
            round(mean(answer_lengths), 2)
            if answer_lengths
            else None
        ),
    }


def main():
    with BENCHMARK_PATH.open("r", encoding="utf-8") as f:
        cases = json.load(f)

    if len(cases) < MEASURED_RUNS:
        raise RuntimeError(
            f"benchmark_analysis.json contains {len(cases)} cases, "
            f"but ANALYSIS_MEASURED_RUNS={MEASURED_RUNS}"
        )

    token = get_auth_token()

    print("Running LLM analysis latency benchmark")
    print(f"Warm-up runs: {WARMUP_RUNS}")
    print(f"Measured runs: {MEASURED_RUNS}")

    warmup_cases = cases[:WARMUP_RUNS]
    measured_cases = cases[:MEASURED_RUNS]

    print("\nWarm-up:")
    for case in warmup_cases:
        result = time_analysis_request(case, token)
        print(
            f"  {case['id']} status={result['status_code']} "
            f"time={result['elapsed_ms']:.2f} ms"
        )

    print("\nMeasured:")
    measurements = []

    for index, case in enumerate(measured_cases, start=1):
        result = time_analysis_request(case, token)
        measurements.append(result)

        print(
            f"  {index}/{MEASURED_RUNS} {case['id']} "
            f"status={result['status_code']} "
            f"time={result['elapsed_ms']:.2f} ms "
            f"model={result['model']}"
        )

    summary = summarize(measurements)

    print("\nSummary:")
    print(json.dumps(summary, indent=2, ensure_ascii=False))

    with RESULTS_CSV_PATH.open("w", encoding="utf-8", newline="") as f:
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
            "mean_answer_length_chars",
        ]

        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerow(summary)

    with RESULTS_JSON_PATH.open("w", encoding="utf-8") as f:
        json.dump(
            {
                "warmup_runs": WARMUP_RUNS,
                "measured_runs": MEASURED_RUNS,
                "summary": summary,
                "measurements": measurements,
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