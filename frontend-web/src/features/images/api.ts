import { apiRequest } from "@/shared/api/client";
import { USE_MOCK_API } from "@/shared/api/config";
import { getMockImageById, getMockSimilarImages } from "@/mocks/images";
import type { CatalogImage } from "@/features/images/types";
import {
    mapImageDetailsToCatalogImage,
    mapSearchResultToCatalogImage,
    type ImageDetailsDto,
    type ImageSearchResultDto,
} from "@/features/images/mappers";

export async function getImageById(imageId: string): Promise<CatalogImage | undefined> {
    if (USE_MOCK_API) {
        return getMockImageById(imageId);
    }

    const response = await apiRequest<ImageDetailsDto>(
        `/api/v1/images/${encodeURIComponent(imageId)}`
    );

    return mapImageDetailsToCatalogImage(response);
}

export async function getSimilarImages(
    imageId: string,
    limit = 5
): Promise<CatalogImage[]> {
    if (USE_MOCK_API) {
        return getMockSimilarImages(imageId);
    }

    const response = await apiRequest<ImageSearchResultDto[]>(
        `/api/v1/images/${encodeURIComponent(imageId)}/similar?limit=${limit}`
    );

    return response.map(mapSearchResultToCatalogImage);
}