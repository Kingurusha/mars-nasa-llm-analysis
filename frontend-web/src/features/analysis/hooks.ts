import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
    createImageAnalysis,
    deleteAnalysisRecord,
    getAnalysisRecords,
} from "@/features/analysis/api";
import type { CreateImageAnalysisRequest } from "@/features/analysis/types";

export function useAnalysisRecords() {
    return useQuery({
        queryKey: ["analysis-records"],
        queryFn: getAnalysisRecords,
    });
}

export function useImageAnalysisRecords(imageId: string | undefined) {
    const analysisRecordsResult = useAnalysisRecords();

    const records =
        analysisRecordsResult.data?.filter((record) => record.imageId === imageId) ??
        [];

    return {
        ...analysisRecordsResult,
        data: records,
    };
}

export function useCreateImageAnalysis() {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: (request: CreateImageAnalysisRequest) =>
            createImageAnalysis(request),
        onSuccess: (_record, request) => {
            queryClient.invalidateQueries({
                queryKey: ["analysis-records"],
            });

            queryClient.invalidateQueries({
                queryKey: ["analysis-records", request.imageId],
            });
        },
    });
}

export function useDeleteAnalysisRecord() {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: (recordId: string) => deleteAnalysisRecord(recordId),
        onSuccess: () => {
            queryClient.invalidateQueries({
                queryKey: ["analysis-records"],
            });
        },
    });
}