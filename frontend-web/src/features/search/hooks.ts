import { useQuery } from "@tanstack/react-query";

import { getSearchFilterOptions, searchImages } from "@/features/search/api";
import type { ImageSearchRequest } from "@/features/search/types";

export function useImageSearch(filters: ImageSearchRequest) {
    return useQuery({
        queryKey: ["image-search", filters],
        queryFn: () => searchImages(filters),
    });
}

export function useSearchFilterOptions() {
    return useQuery({
        queryKey: ["search-filter-options"],
        queryFn: getSearchFilterOptions,
    });
}