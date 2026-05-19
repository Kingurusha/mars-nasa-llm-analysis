package cz.cvut.fel.mars.servicedata.ingestion.api.dto;

import cz.cvut.fel.mars.servicedata.ingestion.domain.IngestionProfile;

import java.time.Instant;
import java.util.List;

public record IngestionProfileResponse(
        String profileKey,
        boolean enabled,
        String q,
        List<String> fq,
        Integer rows,
        List<String> fl,
        Integer maxPagesPerRun,
        Integer maxProductsPerRun,
        Instant createdAt,
        Instant updatedAt
) {
    public static IngestionProfileResponse from(IngestionProfile profile) {
        return new IngestionProfileResponse(
                profile.getProfileKey(),
                profile.isEnabled(),
                profile.getQ(),
                profile.getFq() == null ? List.of() : List.copyOf(profile.getFq()),
                profile.getRows(),
                profile.getFl() == null ? List.of() : List.copyOf(profile.getFl()),
                profile.getMaxPagesPerRun(),
                profile.getMaxProductsPerRun(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
