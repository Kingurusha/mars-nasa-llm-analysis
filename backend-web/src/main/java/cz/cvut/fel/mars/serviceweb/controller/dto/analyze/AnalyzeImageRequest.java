package cz.cvut.fel.mars.serviceweb.controller.dto.analyze;

import jakarta.validation.constraints.NotBlank;

public record AnalyzeImageRequest(
        @NotBlank
        String imageId,

        @NotBlank
        String prompt
) {
}
