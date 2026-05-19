package cz.cvut.fel.mars.serviceweb.controller.dto.image;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record ImageSearchRequest(
        String query,
        String mission,
        String instrument,

        @Min(1)
        @Max(100)
        Integer limit
) {
    public ImageSearchRequest withDefaultLimit(int defaultLimit) {
        return new ImageSearchRequest(
                query,
                mission,
                instrument,
                limit == null ? defaultLimit : limit
        );
    }
}
