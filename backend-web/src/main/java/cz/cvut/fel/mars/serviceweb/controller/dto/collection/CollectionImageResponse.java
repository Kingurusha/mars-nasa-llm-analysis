package cz.cvut.fel.mars.serviceweb.controller.dto.collection;

import java.time.Instant;
import java.util.UUID;

public record CollectionImageResponse(
        UUID id,
        String imageId,
        String mission,
        String instrument,
        String target,
        String thumbnailUrl,
        String browseUrl,
        String imageFileUrl,
        Instant addedAt
) {
}
