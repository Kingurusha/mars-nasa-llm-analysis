package cz.cvut.fel.mars.serviceweb.controller.dto.image;

import java.time.Instant;

public record ImageDetails(
        String productId,
        String productType,
        String mission,
        String instrument,
        String instrumentHost,
        String spacecraft,
        String target,
        Instant startTime,
        Instant stopTime,
        String labelUrl,
        String dataUrl,
        String browseUrl,
        String thumbnailUrl,
        Instant fetchedAt,
        String bucket,
        String objectKey
) {
}
