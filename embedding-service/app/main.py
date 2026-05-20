import io
import os
from typing import List

import numpy as np
import torch
from fastapi import FastAPI, HTTPException, Request
from pydantic import BaseModel
from PIL import Image
from sentence_transformers import SentenceTransformer
from transformers import CLIPModel, CLIPProcessor


DEVICE = "cuda" if torch.cuda.is_available() else "cpu"

CLIP_MODEL_NAME = os.getenv(
    "CLIP_MODEL_NAME",
    "openai/clip-vit-base-patch32",
)

TEXT_MODEL_NAME = os.getenv(
    "TEXT_MODEL_NAME",
    "sentence-transformers/clip-ViT-B-32-multilingual-v1",
)

DIM = int(os.getenv("EMBEDDING_DIM", "512"))


class TextEmbedRequest(BaseModel):
    text: str


class EmbedResponse(BaseModel):
    dim: int
    vector: List[float]


app = FastAPI(title="Mars Embedding Service")


@app.on_event("startup")
def startup() -> None:
    app.state.clip_model = CLIPModel.from_pretrained(CLIP_MODEL_NAME).to(DEVICE)
    app.state.clip_model.eval()

    app.state.clip_processor = CLIPProcessor.from_pretrained(CLIP_MODEL_NAME)

    app.state.text_model = SentenceTransformer(TEXT_MODEL_NAME, device=DEVICE)

    print(
        f"Embedding service started. "
        f"DEVICE={DEVICE}, "
        f"CLIP_MODEL_NAME={CLIP_MODEL_NAME}, "
        f"TEXT_MODEL_NAME={TEXT_MODEL_NAME}, "
        f"DIM={DIM}",
        flush=True,
    )


@app.get("/health")
def health():
    return {
        "status": "ok",
        "device": DEVICE,
        "dim": DIM,
        "clipModel": CLIP_MODEL_NAME,
        "textModel": TEXT_MODEL_NAME,
    }


@app.post("/embed/text", response_model=EmbedResponse)
def embed_text(req: TextEmbedRequest):
    text = (req.text or "").strip()

    if not text:
        raise HTTPException(status_code=400, detail="Empty text")

    text_model: SentenceTransformer = app.state.text_model

    vec = text_model.encode(
        [text],
        normalize_embeddings=True,
    )

    vec = np.array(vec, dtype=np.float32)

    original_shape = vec.shape

    # SentenceTransformer usually returns shape (1, 512)
    if vec.ndim == 2 and vec.shape[0] == 1:
        vec = vec[0]

    if vec.ndim != 1:
        raise HTTPException(
            status_code=500,
            detail=(
                f"Unexpected text embedding shape: "
                f"original_shape={original_shape}, "
                f"final_shape={vec.shape}, "
                f"expected_dim={DIM}"
            ),
        )

    if vec.shape[0] != DIM:
        raise HTTPException(
            status_code=500,
            detail=(
                f"Unexpected text embedding dim: "
                f"original_shape={original_shape}, "
                f"final_shape={vec.shape}, "
                f"expected_dim={DIM}"
            ),
        )

    return EmbedResponse(
        dim=DIM,
        vector=_to_float_list(vec),
    )


@app.post("/embed/image-bytes", response_model=EmbedResponse)
async def embed_image_bytes(request: Request):
    data = await request.body()

    if not data:
        raise HTTPException(status_code=400, detail="Empty image body")

    vec = _embed_image_bytes(app, data)

    return EmbedResponse(
        dim=DIM,
        vector=_to_float_list(vec),
    )


def _embed_image_bytes(app: FastAPI, data: bytes) -> np.ndarray:
    print(f"Received image bytes: {len(data)}", flush=True)

    try:
        image = Image.open(io.BytesIO(data)).convert("RGB")
    except Exception as e:
        raise HTTPException(
            status_code=400,
            detail=f"Failed to decode image: {e}",
        )

    print(f"Decoded image: size={image.size}, mode={image.mode}", flush=True)

    clip_model: CLIPModel = app.state.clip_model
    clip_processor: CLIPProcessor = app.state.clip_processor

    inputs = clip_processor(
        images=image,
        return_tensors="pt",
    )

    pixel_values = inputs["pixel_values"].to(DEVICE)

    print(f"CLIP pixel_values shape: {tuple(pixel_values.shape)}", flush=True)

    try:
        with torch.no_grad():
            vision_outputs = clip_model.vision_model(pixel_values=pixel_values)
            pooled_output = vision_outputs.pooler_output
            feats = clip_model.visual_projection(pooled_output)
    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail=f"CLIP image inference failed: {type(e).__name__}: {e}",
        )

    if not isinstance(feats, torch.Tensor):
        raise HTTPException(
            status_code=500,
            detail=f"CLIP image features is not tensor: type={type(feats)}",
        )

    original_shape = tuple(feats.shape)

    print(f"Raw image embedding tensor shape: {original_shape}", flush=True)

    if feats.ndim == 2 and feats.shape[0] == 1:
        feats = feats[0]

    feats = feats.detach().cpu().numpy().astype(np.float32)

    final_shape = feats.shape

    print(f"Final image embedding shape: {final_shape}", flush=True)

    if feats.ndim != 1:
        raise HTTPException(
            status_code=500,
            detail=(
                f"Unexpected image embedding shape after batch removal: "
                f"original_shape={original_shape}, "
                f"final_shape={final_shape}, "
                f"expected_dim={DIM}"
            ),
        )

    if feats.shape[0] != DIM:
        raise HTTPException(
            status_code=500,
            detail=(
                f"Unexpected image embedding dim: "
                f"original_shape={original_shape}, "
                f"final_shape={final_shape}, "
                f"expected_dim={DIM}"
            ),
        )

    return _l2_normalize(feats)


def _l2_normalize(vec: np.ndarray) -> np.ndarray:
    norm = np.linalg.norm(vec)

    if not np.isfinite(norm) or norm == 0:
        raise HTTPException(
            status_code=500,
            detail="Cannot normalize empty or invalid vector",
        )

    return vec / norm


def _to_float_list(vec: np.ndarray) -> List[float]:
    return vec.astype(np.float32).tolist()