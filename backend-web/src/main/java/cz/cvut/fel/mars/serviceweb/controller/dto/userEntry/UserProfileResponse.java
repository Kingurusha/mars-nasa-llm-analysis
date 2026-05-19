package cz.cvut.fel.mars.serviceweb.controller.dto.userEntry;

import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String username,
        Instant createdAt
) {
}
