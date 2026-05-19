import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
    addImageToCollection,
    createCollection,
    deleteCollection,
    getCollectionDetails,
    getCollections,
    removeImageFromCollection,
    updateCollection,
} from "@/features/collections/api";
import type {
    AddImageToCollectionRequest,
    CreateCollectionRequest,
    UpdateCollectionRequest,
} from "@/features/collections/types";

export function useCollections() {
    return useQuery({
        queryKey: ["collections"],
        queryFn: getCollections,
    });
}

export function useCollectionDetails(collectionId: string | undefined) {
    return useQuery({
        queryKey: ["collection", collectionId],
        queryFn: () => getCollectionDetails(collectionId!),
        enabled: Boolean(collectionId),
    });
}

export function useCreateCollection() {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: (request: CreateCollectionRequest) =>
            createCollection(request),
        onSuccess: () => {
            queryClient.invalidateQueries({
                queryKey: ["collections"],
            });
        },
    });
}

export function useUpdateCollection(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: (request: UpdateCollectionRequest) =>
            updateCollection(collectionId, request),
        onSuccess: () => {
            queryClient.invalidateQueries({
                queryKey: ["collections"],
            });

            queryClient.invalidateQueries({
                queryKey: ["collection", collectionId],
            });
        },
    });
}

export function useDeleteCollection() {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: (collectionId: string) => deleteCollection(collectionId),
        onSuccess: () => {
            queryClient.invalidateQueries({
                queryKey: ["collections"],
            });
        },
    });
}

export function useAddImageToCollection() {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: ({
                         collectionId,
                         request,
                     }: {
            collectionId: string;
            request: AddImageToCollectionRequest;
        }) => addImageToCollection(collectionId, request),
        onSuccess: (_collection, variables) => {
            queryClient.invalidateQueries({
                queryKey: ["collections"],
            });

            queryClient.invalidateQueries({
                queryKey: ["collection", variables.collectionId],
            });
        },
    });
}

export function useRemoveImageFromCollection() {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: ({
                         collectionId,
                         imageId,
                     }: {
            collectionId: string;
            imageId: string;
        }) => removeImageFromCollection(collectionId, imageId),
        onSuccess: (_result, variables) => {
            queryClient.invalidateQueries({
                queryKey: ["collections"],
            });

            queryClient.invalidateQueries({
                queryKey: ["collection", variables.collectionId],
            });
        },
    });
}