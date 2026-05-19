import { useQuery } from "@tanstack/react-query";

import { getImageById, getSimilarImages } from "@/features/images/api";

export function useImageDetails(imageId: string | undefined) {
    return useQuery({
        queryKey: ["image-details", imageId],
        queryFn: () => getImageById(imageId!),
        enabled: Boolean(imageId),
    });
}

type UseSimilarImagesOptions = {
    enabled?: boolean;
    limit?: number;
};

export function useSimilarImages(
    imageId: string | undefined,
    options: UseSimilarImagesOptions = {}
) {
    const limit = options.limit ?? 5;

    return useQuery({
        queryKey: ["similar-images", imageId, limit],
        queryFn: () => getSimilarImages(imageId!, limit),
        enabled: Boolean(imageId) && Boolean(options.enabled),
    });
}