package cz.cvut.fel.mars.serviceweb.controller.dto.analyze;

import java.time.Instant;
import java.util.Map;

public record ExternalAnalyzeResponse(
        String answer,
        String model,
        long responseTimeMs,
        String openAiResponseId,
        Instant analyzedAt,
        Map<String, Object> usage
) {
}
