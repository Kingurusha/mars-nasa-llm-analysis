package cz.cvut.fel.mars.serviceweb.controller.dto.collection;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CollectionDetailsResponse(
        UUID id,
        String name,
        String description,
        List<CollectionImageResponse> images,
        Instant createdAt,
        Instant updatedAt
) {
}
