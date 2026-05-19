package cz.cvut.fel.mars.serviceweb.controller.dto.image;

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
