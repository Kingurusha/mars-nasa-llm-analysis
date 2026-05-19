import { apiRequest } from "@/shared/api/client";
import { USE_MOCK_API } from "@/shared/api/config";
import type { CatalogImage } from "@/features/images/types";
import {
    mapSearchResultToCatalogImage,
    type ImageSearchResultDto,
} from "@/features/images/mappers";
import type {
    ImageSearchRequest,
    SearchFilterOptions,
} from "@/features/search/types";
import { mockImages } from "@/mocks/images";

const ALL_VALUE = "all";

export async function searchImages(
    filters: ImageSearchRequest
): Promise<CatalogImage[]> {
    if (!USE_MOCK_API) {
        const response = await apiRequest<ImageSearchResultDto[]>(
            "/api/v1/images/search",
            {
                method: "POST",
                body: normalizeSearchRequest(filters),
            }
        );

        return response.map(mapSearchResultToCatalogImage);
    }

    const limit = filters.limit ?? 3;
    const normalizedQuery = filters.query?.trim().toLowerCase() ?? "";

    const filteredImages = mockImages.filter((image) => {
        const matchesQuery =
            normalizedQuery.length === 0 ||
            image.title.toLowerCase().includes(normalizedQuery) ||
            image.description.toLowerCase().includes(normalizedQuery) ||
            image.mission.toLowerCase().includes(normalizedQuery) ||
            image.instrument.toLowerCase().includes(normalizedQuery) ||
            image.target.toLowerCase().includes(normalizedQuery);

        const matchesMission =
            !filters.mission ||
            filters.mission === ALL_VALUE ||
            image.mission === filters.mission;

        const matchesInstrument =
            !filters.instrument ||
            filters.instrument === ALL_VALUE ||
            image.instrument === filters.instrument;

        return matchesQuery && matchesMission && matchesInstrument;
    });

    if (normalizedQuery.length === 0) {
        return shuffleImages(filteredImages).slice(0, limit);
    }

    return filteredImages.slice(0, limit);
}

export async function getSearchFilterOptions(): Promise<SearchFilterOptions> {
    if (!USE_MOCK_API) {
        return apiRequest<SearchFilterOptions>("/api/v1/images/filter-options");
    }

    return {
        missions: getUniqueValues(mockImages.map((image) => image.mission)),
        instruments: getUniqueValues(mockImages.map((image) => image.instrument)),
    };
}

function normalizeSearchRequest(filters: ImageSearchRequest) {
    return {
        query: filters.query?.trim() || undefined,
        mission: filters.mission === ALL_VALUE ? undefined : filters.mission,
        instrument:
            filters.instrument === ALL_VALUE ? undefined : filters.instrument,
        limit: filters.limit ?? 3,
    };
}

function getUniqueValues(values: string[]) {
    return Array.from(new Set(values)).sort((a, b) => a.localeCompare(b));
}

function shuffleImages(images: CatalogImage[]) {
    return [...images].sort(() => Math.random() - 0.5);
}