package cz.cvut.fel.mars.servicedata.ingestion.etl.extract;

import cz.cvut.fel.mars.servicedata.ingestion.domain.IngestionProfile;

import java.util.List;
import java.util.Map;

public record AtlasExtractRequest(
        IngestionProfile profile,
        Integer rowsOverride,
        Integer start,
        List<String> extraFq,
        Map<String, String> extraParams
) {
    public AtlasExtractRequest {
        if (profile == null) {
            throw new IllegalArgumentException("profile must not be null");
        }

        if (profile.getProfileKey() == null || profile.getProfileKey().isBlank()) {
            throw new IllegalArgumentException("profileKey must not be blank");
        }
    }

    public String profileKey() {
        return profile.getProfileKey();
    }
}
