package cz.cvut.fel.mars.servicedata.etl.extract;

import java.util.List;
import java.util.Map;

public record AtlasExtractRequest(
        String profileKey,
        Integer rowsOverride,
        String afterProductId,
        List<String> extraFq,
        Map<String, String> extraParams
) {
    public AtlasExtractRequest{
        if (profileKey == null || profileKey.isBlank()){
            throw new IllegalArgumentException("profileKey must not be blank");
        }
    }
}
