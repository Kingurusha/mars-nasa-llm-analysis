from __future__ import annotations

import io
from contextlib import asynccontextmanager
from typing import List

import numpy as np
import torch
from fastapi import FastAPI, Body, HTTPException, Request
from pydantic import BaseModel
from PIL import Image

from transformers import CLIPModel, CLIPProcessor
from sentence_transformers import SentenceTransformer


IMAGE_MODEL_NAME = "openai/clip-vit-base-patch32"
TEXT_MODEL_NAME = "sentence-transformers/clip-ViT-B-32-multilingual-v1"
DEVICE = "cuda" if torch.cuda.is_available() else "cpu"
DIM = 512


class TextEmbedRequest(BaseModel):
    text: str


class EmbedResponse(BaseModel):
    dim: int
    vector: List[float]


def _l2_normalize(v: np.ndarray) -> np.ndarray:
    norm = np.linalg.norm(v)
    return v if norm == 0 else (v / norm)


def _to_float_list(v: np.ndarray) -> List[float]:
    return v.astype(np.float32).tolist()


def _embed_image_bytes(app: FastAPI, data: bytes) -> np.ndarray:
    try:
        image = Image.open(io.BytesIO(data)).convert("RGB")
    except Exception as e:
        raise HTTPException(status_code=400, detail=f"Failed to decode image: {e}")

    clip_model: CLIPModel = app.state.clip_model
    clip_processor: CLIPProcessor = app.state.clip_processor

    inputs = clip_processor(images=image, return_tensors="pt")
    inputs = {k: v.to(DEVICE) for k, v in inputs.items()}

    with torch.no_grad():
        feats = clip_model.get_image_features(**inputs)
        feats = feats[0].detach().cpu().numpy().astype(np.float32)

    if feats.shape[0] != DIM:
        raise HTTPException(status_code=500, detail=f"Unexpected dim: {feats.shape[0]} != {DIM}")

    return _l2_normalize(feats)


@asynccontextmanager
async def lifespan(app: FastAPI):
    # Load models once
    clip_model = CLIPModel.from_pretrained(IMAGE_MODEL_NAME).to(DEVICE)
    clip_model.eval()
    clip_processor = CLIPProcessor.from_pretrained(IMAGE_MODEL_NAME)

    text_model = SentenceTransformer(TEXT_MODEL_NAME, device=DEVICE)

    app.state.clip_model = clip_model
    app.state.clip_processor = clip_processor
    app.state.text_model = text_model

    yield


app = FastAPI(title="Embedding Service", version="1.0.0", lifespan=lifespan)


@app.get("/health")
def health():
    return {"status": "ok", "device": DEVICE, "dim": DIM}


@app.post("/embed/text", response_model=EmbedResponse)
def embed_text(req: TextEmbedRequest):
    text = (req.text or "").strip()
    if not text:
        raise HTTPException(status_code=400, detail="Empty text")

    text_model: SentenceTransformer = app.state.text_model
    vec = text_model.encode([text], normalize_embeddings=True)
    vec = np.array(vec[0], dtype=np.float32)

    if vec.shape[0] != DIM:
        raise HTTPException(status_code=500, detail=f"Unexpected dim: {vec.shape[0]} != {DIM}")

    return EmbedResponse(dim=DIM, vector=_to_float_list(vec))


@app.post("/embed/image-bytes", response_model=EmbedResponse)
async def embed_image_bytes(request: Request):
    data = await request.body()
    if not data:
        raise HTTPException(
            status_code=400,
            detail=(
                "Empty body; "
                f"content-length={request.headers.get('content-length')}; "
                f"transfer-encoding={request.headers.get('transfer-encoding')}; "
                f"content-type={request.headers.get('content-type')}"
            ),
        )

    vec = _embed_image_bytes(app, data)
    return EmbedResponse(dim=DIM, vector=_to_float_list(vec))
