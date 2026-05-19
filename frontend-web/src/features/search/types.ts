export type ImageSearchFilters = {
    query: string;
    mission: string;
    instrument: string;
    limit: number;
};

export type ImageSearchRequest = Partial<ImageSearchFilters>;

export type SearchFilterOptions = {
    missions: string[];
    instruments: string[];
};