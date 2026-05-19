package cz.cvut.fel.mars.serviceweb.controller.dto.collection;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateCollectionRequest(
        @NotBlank
        @Size(max = 150)
        String name,

        @Size(max = 2000)
        String description
) {
}
