import { apiRequest } from "@/shared/api/client";
import type {
    AddImageToCollectionRequest,
    CollectionDetails,
    CollectionSummary,
    CreateCollectionRequest,
    UpdateCollectionRequest,
} from "@/features/collections/types";

export function getCollections(): Promise<CollectionSummary[]> {
    return apiRequest<CollectionSummary[]>("/api/collections");
}

export function createCollection(
    request: CreateCollectionRequest
): Promise<CollectionDetails> {
    return apiRequest<CollectionDetails>("/api/collections", {
        method: "POST",
        body: request,
    });
}

export function getCollectionDetails(
    collectionId: string
): Promise<CollectionDetails> {
    return apiRequest<CollectionDetails>(
        `/api/collections/${encodeURIComponent(collectionId)}`
    );
}

export function updateCollection(
    collectionId: string,
    request: UpdateCollectionRequest
): Promise<CollectionDetails> {
    return apiRequest<CollectionDetails>(
        `/api/collections/${encodeURIComponent(collectionId)}`,
        {
            method: "PUT",
            body: request,
        }
    );
}

export function deleteCollection(collectionId: string): Promise<void> {
    return apiRequest<void>(
        `/api/collections/${encodeURIComponent(collectionId)}`,
        {
            method: "DELETE",
        }
    );
}

export function addImageToCollection(
    collectionId: string,
    request: AddImageToCollectionRequest
): Promise<CollectionDetails> {
    return apiRequest<CollectionDetails>(
        `/api/collections/${encodeURIComponent(collectionId)}/images`,
        {
            method: "POST",
            body: request,
        }
    );
}

export function removeImageFromCollection(
    collectionId: string,
    imageId: string
): Promise<void> {
    return apiRequest<void>(
        `/api/collections/${encodeURIComponent(
            collectionId
        )}/images/${encodeURIComponent(imageId)}`,
        {
            method: "DELETE",
        }
    );
}