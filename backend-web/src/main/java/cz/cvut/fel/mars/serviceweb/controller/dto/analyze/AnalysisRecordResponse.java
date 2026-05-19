package cz.cvut.fel.mars.serviceweb.controller.dto.analyze;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AnalysisRecordResponse(
        UUID id,
        UUID userId,
        String imageId,
        String prompt,
        String answer,
        String model,
        long responseTimeMs,
        String openAiResponseId,
        Instant analyzedAt,
        String mimeType,
        Map<String, Object> imageMetadata,
        Map<String, Object> usage,
        Instant createdAt
) {
}
