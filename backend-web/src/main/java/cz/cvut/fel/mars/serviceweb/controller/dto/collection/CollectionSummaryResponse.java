package cz.cvut.fel.mars.serviceweb.controller.dto.collection;

import java.time.Instant;
import java.util.UUID;

public record CollectionSummaryResponse(
        UUID id,
        String name,
        String description,
        int imageCount,
        Instant createdAt,
        Instant updatedAt
) {
}
