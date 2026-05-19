package cz.cvut.fel.mars.serviceweb.controller.dto.collection;

import jakarta.validation.constraints.NotBlank;

public record AddImageToCollectionRequest(
        @NotBlank
        String imageId
) {
}
