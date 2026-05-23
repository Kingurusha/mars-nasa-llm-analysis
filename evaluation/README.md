# Evaluation

This directory contains small Python scripts used to evaluate the local Mars image catalog prototype.

The scripts are not part of the runtime application. They are used after the system has been started and populated with image metadata, stored browse images, and Qdrant vectors.

## What is evaluated

The evaluation covers five practical checks:

| Area | Script | Output |
|---|---|---|
| Dataset snapshot | `scripts/run_dataset_snapshot.py` | Counts from PostgreSQL, MinIO and Qdrant |
| Index consistency | `scripts/run_index_consistency.py` | Checks whether stored products, images and vectors are aligned |
| Retrieval quality | `scripts/run_retrieval_benchmark.py` | Precision@3, Precision@5 and Precision@10 for benchmark queries |
| API latency | `scripts/run_latency_benchmark.py` | Latency for search, similar images, metadata search and image details |
| Analysis latency | `scripts/run_analysis_latency_benchmark.py` | Latency for LLM image analysis requests |
| Similarity consistency | `scripts/run_similarity_consistency.py` | Stability and reciprocity of similar-image results |

## Directory structure

```text
evaluation/
├── benchmark_analysis.json
├── benchmark_queries.json
├── benchmark_similarity.json
├── requirements.txt
├── scripts/
│   ├── run_analysis_latency_benchmark.py
│   ├── run_dataset_snapshot.py
│   ├── run_index_consistency.py
│   ├── run_latency_benchmark.py
│   ├── run_retrieval_benchmark.py
│   └── run_similarity_consistency.py
└── results/
```

`results/` is created and updated by the scripts. The repository may also contain saved result folders from previous evaluation runs.

## Requirements

Install the Python dependencies from this directory:

```bash
cd evaluation
python -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
```

On Windows PowerShell:

```powershell
cd evaluation
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

## Configuration

The scripts read configuration from `evaluation/.env` using `python-dotenv`.

The file should contain connection settings for the local PostgreSQL database, MinIO, Qdrant, data-service and backend-web analysis API. Do not commit real secrets if you change them for another environment.

Used variables:

| Variable | Used by |
|---|---|
| `POSTGRES_DB` | Dataset snapshot, index consistency |
| `POSTGRES_USER` | Dataset snapshot, index consistency |
| `POSTGRES_PASSWORD` | Dataset snapshot, index consistency |
| `POSTGRES_HOST` | Dataset snapshot, index consistency |
| `POSTGRES_PORT` | Dataset snapshot, index consistency |
| `MINIO_ENDPOINT_PUBLIC` | Dataset snapshot, index consistency |
| `MINIO_ROOT_USER` | Dataset snapshot, index consistency |
| `MINIO_ROOT_PASSWORD` | Dataset snapshot, index consistency |
| `MINIO_BUCKET` | Dataset snapshot, index consistency |
| `QDRANT_URL_PUBLIC` | Dataset snapshot, index consistency |
| `QDRANT_COLLECTION` | Dataset snapshot, index consistency |
| `EXPECTED_VECTOR_DIMENSION` | Index consistency |
| `SEARCH_API_URL` | Retrieval benchmark, API latency benchmark |
| `DATA_API_BASE_URL` | API latency benchmark, similarity consistency benchmark |
| `LATENCY_WARMUP_RUNS` | API latency benchmark |
| `LATENCY_MEASURED_RUNS` | API latency benchmark |
| `LATENCY_TEST_PRODUCT_ID` | API latency benchmark |
| `ANALYSIS_API_URL` | Analysis latency benchmark |
| `AUTH_LOGIN_URL` | Analysis latency benchmark |
| `ANALYSIS_AUTH_TOKEN` | Analysis latency benchmark, optional alternative to username/password login |
| `ANALYSIS_USERNAME` | Analysis latency benchmark |
| `ANALYSIS_PASSWORD` | Analysis latency benchmark |
| `ANALYSIS_WARMUP_RUNS` | Analysis latency benchmark |
| `ANALYSIS_MEASURED_RUNS` | Analysis latency benchmark |
| `SIMILARITY_LIMIT` | Similarity consistency benchmark |
| `SIMILARITY_REPEATED_RUNS` | Similarity consistency benchmark |

Some scripts define localhost fallback values for URLs and run counts, but database and MinIO credentials must be configured for the local setup.

## Benchmark data

The benchmark files are simple JSON files:

- `benchmark_queries.json` contains 25 manually judged search queries and relevant product IDs.
- `benchmark_analysis.json` contains 10 image analysis test cases.
- `benchmark_similarity.json` contains 30 anchor images for similar-image checks.

The product IDs in these files must exist in the local indexed dataset. If the dataset changes, the benchmark files should be reviewed as well.

## Running the scripts

Run the scripts from the project root or from the `evaluation` directory. The examples below assume that the current directory is `evaluation`.

Create a dataset snapshot:

```bash
python scripts/run_dataset_snapshot.py
```

Check consistency between PostgreSQL, MinIO and Qdrant:

```bash
python scripts/run_index_consistency.py
```

Run the retrieval benchmark:

```bash
python scripts/run_retrieval_benchmark.py
```

Run the API latency benchmark:

```bash
python scripts/run_latency_benchmark.py
```

Run the LLM analysis latency benchmark:

```bash
python scripts/run_analysis_latency_benchmark.py
```

Run the similarity consistency benchmark:

```bash
python scripts/run_similarity_consistency.py
```

## Output files

All scripts write their output to `evaluation/results/`.

Typical output files:

```text
results/
├── analysis_latency_results.csv
├── analysis_latency_results.json
├── dataset_snapshot.json
├── index_consistency.csv
├── index_consistency.json
├── latency_results.csv
├── latency_results.json
├── retrieval_results.csv
├── retrieval_results.json
├── similarity_consistency.csv
└── similarity_consistency.json
```

CSV files are useful for tables and summaries. JSON files keep more detailed data, including raw API responses or per-run measurements where applicable.

## Notes

- Start the required services before running the benchmarks.
- Run ingestion before evaluation, otherwise the product IDs from the benchmark files may not exist.
- The analysis latency benchmark calls the backend analysis API and may trigger real LLM requests depending on the configured environment.
- The retrieval benchmark measures only against the manually listed relevant product IDs in `benchmark_queries.json`; it is not a full scientific relevance evaluation.
- The similarity consistency benchmark checks result stability and reciprocal similarity, not visual correctness by itself.
