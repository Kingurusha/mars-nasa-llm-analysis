package cz.cvut.fel.mars.serviceanalysis.api.dto;

public record AnalyzeRequest(
        String bucket,
        String objectKey,
        String question
) {}
