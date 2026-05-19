export type AnalysisMetadata = Record<string, unknown>;

export type AnalysisRecord = {
    id: string;
    userId?: string;
    imageId: string;
    prompt: string;
    answer: string;
    model: string;
    responseTimeMs?: number | null;
    openAiResponseId?: string | null;
    analyzedAt?: string | null;
    mimeType?: string | null;
    imageMetadata: AnalysisMetadata;
    usage?: AnalysisMetadata | null;
    createdAt: string;
};

export type CreateImageAnalysisRequest = {
    imageId: string;
    prompt: string;
};

export type CreateImageAnalysisResponse = AnalysisRecord;