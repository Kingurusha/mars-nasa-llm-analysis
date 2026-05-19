package cz.cvut.fel.mars.serviceweb.controller.dto.userEntry;

import java.util.UUID;

public record AuthResponse(
        UUID userId,
        String username,
        String token
) {
}
