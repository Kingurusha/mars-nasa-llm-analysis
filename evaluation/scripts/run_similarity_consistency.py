import csv
import json
import os
from pathlib import Path
from statistics import mean

import requests
from dotenv import load_dotenv


EVALUATION_DIR = Path(__file__).resolve().parents[1]
RESULTS_DIR = EVALUATION_DIR / "results"
RESULTS_DIR.mkdir(parents=True, exist_ok=True)

load_dotenv(EVALUATION_DIR / ".env")

DATA_API_BASE_URL = os.getenv(
    "DATA_API_BASE_URL",
    "http://127.0.0.1:8083",
).rstrip("/")

SIMILARITY_LIMIT = int(os.getenv("SIMILARITY_LIMIT", "5"))
SIMILARITY_REPEATED_RUNS = int(os.getenv("SIMILARITY_REPEATED_RUNS", "5"))

BENCHMARK_PATH = EVALUATION_DIR / "benchmark_similarity.json"
RESULTS_CSV_PATH = RESULTS_DIR / "similarity_consistency.csv"
RESULTS_JSON_PATH = RESULTS_DIR / "similarity_consistency.json"


def extract_product_id(item):
    candidates = [
        "productId",
        "product_id",
        "id",
        "atlasProductId",
    ]

    for key in candidates:
        if isinstance(item, dict) and key in item and item[key]:
            return item[key]

    if isinstance(item, dict) and "product" in item and isinstance(item["product"], dict):
        for key in candidates:
            if key in item["product"] and item["product"][key]:
                return item["product"][key]

    raise KeyError(f"Could not extract product id from item: {item}")


def extract_items(response_json):
    if isinstance(response_json, list):
        return response_json

    for key in ["items", "results", "content", "images", "data"]:
        if key in response_json and isinstance(response_json[key], list):
            return response_json[key]

    raise KeyError(f"Could not extract result items from response: {response_json}")


def get_similar_product_ids(product_id, limit):
    url = f"{DATA_API_BASE_URL}/api/images/{product_id}/similar?limit={limit}"

    response = requests.get(url, timeout=120)
    response.raise_for_status()

    response_json = response.json()
    items = extract_items(response_json)

    return [extract_product_id(item) for item in items[:limit]]


def overlap_at_k(reference_ids, candidate_ids, k):
    reference_top_k = set(reference_ids[:k])
    candidate_top_k = set(candidate_ids[:k])

    if k == 0:
        return 0.0

    return len(reference_top_k.intersection(candidate_top_k)) / k


def repeated_overlap(runs, k):
    if len(runs) <= 1:
        return 1.0

    reference = runs[0]
    overlaps = []

    for run in runs[1:]:
        overlaps.append(overlap_at_k(reference, run, k))

    return mean(overlaps)


def reciprocal_at_k(anchor_id, similar_ids, k):
    checked_pairs = 0
    reciprocal_pairs = 0
    details = []

    for similar_id in similar_ids[:k]:
        checked_pairs += 1

        reverse_ids = get_similar_product_ids(similar_id, k)

        is_reciprocal = anchor_id in reverse_ids[:k]

        if is_reciprocal:
            reciprocal_pairs += 1

        details.append({
            "similar_id": similar_id,
            "reverse_similar_ids": reverse_ids,
            "is_reciprocal": is_reciprocal,
        })

    value = reciprocal_pairs / checked_pairs if checked_pairs else 0.0

    return value, reciprocal_pairs, checked_pairs, details


def main():
    with BENCHMARK_PATH.open("r", encoding="utf-8") as f:
        anchors = json.load(f)

    csv_rows = []
    json_results = []

    for index, anchor in enumerate(anchors, start=1):
        anchor_id = anchor["anchor_product_id"]

        print(f"\n{index}/{len(anchors)} {anchor['id']} {anchor_id}")

        runs = []

        for run_index in range(SIMILARITY_REPEATED_RUNS):
            ids = get_similar_product_ids(anchor_id, SIMILARITY_LIMIT)
            runs.append(ids)
            print(f"  run {run_index + 1}: {' '.join(ids)}")

        first_run = runs[0]

        self_in_results = anchor_id in first_run[:SIMILARITY_LIMIT]
        repeated_overlap_value = repeated_overlap(runs, SIMILARITY_LIMIT)

        (
            reciprocal_value,
            reciprocal_pairs,
            checked_pairs,
            reciprocal_details,
        ) = reciprocal_at_k(anchor_id, first_run, SIMILARITY_LIMIT)

        row = {
            "anchor_case_id": anchor["id"],
            "anchor_product_id": anchor_id,
            "category": anchor.get("category", ""),
            "k": SIMILARITY_LIMIT,
            "repeated_runs": SIMILARITY_REPEATED_RUNS,
            "self_in_results": self_in_results,
            "self_exclusion_pass": not self_in_results,
            "repeated_overlap_at_k": round(repeated_overlap_value, 4),
            "reciprocal_at_k": round(reciprocal_value, 4),
            "reciprocal_pairs": reciprocal_pairs,
            "checked_pairs": checked_pairs,
            "first_run_product_ids": " ".join(first_run),
        }

        csv_rows.append(row)

        json_results.append({
            **row,
            "runs": runs,
            "reciprocal_details": reciprocal_details,
        })

        print(
            f"  self_exclusion_pass={row['self_exclusion_pass']} "
            f"overlap@{SIMILARITY_LIMIT}={row['repeated_overlap_at_k']} "
            f"reciprocal@{SIMILARITY_LIMIT}={row['reciprocal_at_k']}"
        )

    self_exclusion_pass_rate = mean(
        1.0 if row["self_exclusion_pass"] else 0.0
        for row in csv_rows
    )

    mean_repeated_overlap = mean(
        row["repeated_overlap_at_k"]
        for row in csv_rows
    )

    mean_reciprocal = mean(
        row["reciprocal_at_k"]
        for row in csv_rows
    )

    summary = {
        "anchors": len(csv_rows),
        "k": SIMILARITY_LIMIT,
        "repeated_runs_per_anchor": SIMILARITY_REPEATED_RUNS,
        "self_exclusion_pass_rate": round(self_exclusion_pass_rate, 4),
        "self_exclusion_error_rate": round(1.0 - self_exclusion_pass_rate, 4),
        "mean_repeated_overlap_at_k": round(mean_repeated_overlap, 4),
        "mean_reciprocal_at_k": round(mean_reciprocal, 4),
    }

    fieldnames = [
        "anchor_case_id",
        "anchor_product_id",
        "category",
        "k",
        "repeated_runs",
        "self_in_results",
        "self_exclusion_pass",
        "repeated_overlap_at_k",
        "reciprocal_at_k",
        "reciprocal_pairs",
        "checked_pairs",
        "first_run_product_ids",
    ]

    with RESULTS_CSV_PATH.open("w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(csv_rows)

    with RESULTS_JSON_PATH.open("w", encoding="utf-8") as f:
        json.dump(
            {
                "summary": summary,
                "results": json_results,
            },
            f,
            indent=2,
            ensure_ascii=False,
        )

    print("\nSummary:")
    print(json.dumps(summary, indent=2, ensure_ascii=False))

    print()
    print(f"CSV saved to:  {RESULTS_CSV_PATH}")
    print(f"JSON saved to: {RESULTS_JSON_PATH}")


if __name__ == "__main__":
    main()