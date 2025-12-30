package cz.cvut.fel.mars.servicedata.vector.dto;

import java.util.Map;

public record QdrantSearchHit(
        String id,
        double score,
        Map<String, Object> payload
) {}
