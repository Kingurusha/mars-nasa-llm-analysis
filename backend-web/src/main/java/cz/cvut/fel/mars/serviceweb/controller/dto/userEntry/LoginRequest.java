package cz.cvut.fel.mars.serviceweb.controller.dto.userEntry;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank
        String username,

        @NotBlank
        String password
) {
}
