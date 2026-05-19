package cz.cvut.fel.mars.servicedata.ingestion.api.dto;

import java.util.List;

public record IngestionProfileRequest(
        String profileKey,
        Boolean enabled,
        String q,
        List<String> fq,
        Integer rows,
        List<String> fl,
        Integer maxPagesPerRun,
        Integer maxProductsPerRun
) {
}
