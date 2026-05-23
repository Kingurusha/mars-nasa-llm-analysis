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

SEARCH_API_URL = os.getenv(
    "SEARCH_API_URL",
    "http://127.0.0.1:8083/api/images/search"
)

BENCHMARK_PATH = EVALUATION_DIR / "benchmark_queries.json"
RESULTS_CSV_PATH = RESULTS_DIR / "retrieval_results.csv"
RESULTS_JSON_PATH = RESULTS_DIR / "retrieval_results.json"


def extract_product_id(item):
    candidates = [
        "productId",
        "product_id",
        "id",
        "atlasProductId",
    ]

    for key in candidates:
        if key in item and item[key]:
            return item[key]

    if "product" in item and isinstance(item["product"], dict):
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


def call_search_api(query, limit):
    payload_variants = [
        {"query": query, "limit": limit},
        {"text": query, "limit": limit},
        {"q": query, "limit": limit},
    ]

    last_error = None

    for payload in payload_variants:
        try:
            response = requests.post(
                SEARCH_API_URL,
                json=payload,
                timeout=60,
            )

            if response.status_code >= 400:
                last_error = RuntimeError(
                    f"HTTP {response.status_code}: {response.text}"
                )
                continue

            return response.json()

        except Exception as exc:
            last_error = exc

    raise RuntimeError(f"Search API failed. Last error: {last_error}")


def precision_at_k(returned_ids, relevant_ids, k):
    top_k = returned_ids[:k]
    relevant_in_top_k = sum(1 for product_id in top_k if product_id in relevant_ids)
    return relevant_in_top_k / k, relevant_in_top_k


def main():
    with BENCHMARK_PATH.open("r", encoding="utf-8") as f:
        benchmark_queries = json.load(f)

    all_json_results = []
    csv_rows = []

    for query_case in benchmark_queries:
        query_id = query_case["id"]
        query = query_case["query"]
        k = int(query_case.get("k", 10))
        relevant_ids = set(query_case["relevant_product_ids"])

        response_json = call_search_api(query=query, limit=k)
        items = extract_items(response_json)
        returned_ids = [extract_product_id(item) for item in items[:k]]

        p3, rel3 = precision_at_k(returned_ids, relevant_ids, 3)
        p5, rel5 = precision_at_k(returned_ids, relevant_ids, 5)
        p10, rel10 = precision_at_k(returned_ids, relevant_ids, 10)

        row = {
            "query_id": query_id,
            "query": query,
            "returned_count": len(returned_ids),
            "judged_relevant_count": len(relevant_ids),
            "relevant_at_3": rel3,
            "precision_at_3": round(p3, 4),
            "relevant_at_5": rel5,
            "precision_at_5": round(p5, 4),
            "relevant_at_10": rel10,
            "precision_at_10": round(p10, 4),
            "returned_product_ids": " ".join(returned_ids),
        }

        csv_rows.append(row)

        all_json_results.append({
            **row,
            "returned_product_ids": returned_ids,
            "relevant_product_ids": list(relevant_ids),
            "raw_response": response_json,
        })

        print(
            f"{query_id}: "
            f"P@3={p3:.2f}, P@5={p5:.2f}, P@10={p10:.2f}"
        )

    fieldnames = [
        "query_id",
        "query",
        "returned_count",
        "judged_relevant_count",
        "relevant_at_3",
        "precision_at_3",
        "relevant_at_5",
        "precision_at_5",
        "relevant_at_10",
        "precision_at_10",
        "returned_product_ids",
    ]

    with RESULTS_CSV_PATH.open("w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(csv_rows)

    with RESULTS_JSON_PATH.open("w", encoding="utf-8") as f:
        json.dump(all_json_results, f, indent=2, ensure_ascii=False)

    mean_p3 = mean(row["precision_at_3"] for row in csv_rows)
    mean_p5 = mean(row["precision_at_5"] for row in csv_rows)
    mean_p10 = mean(row["precision_at_10"] for row in csv_rows)

    print()
    print("Summary:")
    print(f"Mean precision@3:  {mean_p3:.4f}")
    print(f"Mean precision@5:  {mean_p5:.4f}")
    print(f"Mean precision@10: {mean_p10:.4f}")
    print()
    print(f"CSV saved to:  {RESULTS_CSV_PATH}")
    print(f"JSON saved to: {RESULTS_JSON_PATH}")


if __name__ == "__main__":
    main()