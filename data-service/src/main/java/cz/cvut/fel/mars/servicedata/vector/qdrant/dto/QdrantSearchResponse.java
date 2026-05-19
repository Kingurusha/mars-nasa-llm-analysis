package cz.cvut.fel.mars.servicedata.vector.qdrant.dto;

public record QdrantSearchResponse(
        java.util.List<QdrantSearchHit> result
) {}
