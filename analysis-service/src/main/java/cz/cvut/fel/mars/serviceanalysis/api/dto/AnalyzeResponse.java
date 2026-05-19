package cz.cvut.fel.mars.serviceanalysis.api.dto;

import java.time.Instant;
import java.util.Map;

public record AnalyzeResponse(
        String answer,
        String model,
        long responseTimeMs,
        String openAiResponseId,
        Instant analyzedAt,
        Map<String, Object> usage
) {}
