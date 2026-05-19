package cz.cvut.fel.mars.serviceanalysis.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record AnalyzeRequest(
        @NotNull
        @NotEmpty
        byte[] image,

        @NotBlank
        String prompt,

        Map<String, Object> metadata,

        String mimeType
) {}
