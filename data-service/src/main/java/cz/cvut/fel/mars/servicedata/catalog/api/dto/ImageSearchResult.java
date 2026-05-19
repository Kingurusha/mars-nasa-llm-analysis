package cz.cvut.fel.mars.servicedata.catalog.api.dto;

public record ImageSearchResult(
        String productId,
        String bucket,
        String objectKey,
        String kind,
        String mission,
        String instrument,
        Double score,
        SearchSource source
) {
    public enum SearchSource {
        SEMANTIC,
        RANDOM,
        SIMILAR
    }
}
