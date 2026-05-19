package cz.cvut.fel.mars.servicedata.catalog.service;

import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageFileData;
import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageSearchResult;
import cz.cvut.fel.mars.servicedata.infrastructure.vector.EmbeddingClient;
import cz.cvut.fel.mars.servicedata.infrastructure.vector.QdrantClient;
import cz.cvut.fel.mars.servicedata.vector.qdrant.dto.QdrantSearchHit;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class SimilarImagesService {

    private static final int DEFAULT_LIMIT = 5;
    private static final int MIN_LIMIT = 1;
    private static final int MAX_LIMIT = 10;

    private final ImageFileService imageFileService;
    private final EmbeddingClient embeddingClient;
    private final QdrantClient qdrantClient;

    public SimilarImagesService(
            ImageFileService imageFileService,
            EmbeddingClient embeddingClient,
            QdrantClient qdrantClient
    ) {
        this.imageFileService = imageFileService;
        this.embeddingClient = embeddingClient;
        this.qdrantClient = qdrantClient;
    }

    public Optional<List<ImageSearchResult>> findSimilarByProductId(String productId, int limit) {
        if (productId == null || productId.isBlank()) {
            return Optional.empty();
        }

        String normalizedProductId = productId.trim();

        Optional<ImageFileData> imageFileData = imageFileService.findBrowseFileByProductId(normalizedProductId);

        if (imageFileData.isEmpty()) {
            return Optional.empty();
        }

        float[] imageVector = embeddingClient.embedImageBytes(imageFileData.get().bytes());

        List<ImageSearchResult> results = qdrantClient
                .searchSimilar(
                        imageVector,
                        normalizedProductId,
                        normalizeLimit(limit)
                )
                .stream()
                .map(this::mapQdrantHit)
                .toList();

        return Optional.of(results);
    }

    private ImageSearchResult mapQdrantHit(QdrantSearchHit hit) {
        Map<String, Object> payload = hit.payload();

        return new ImageSearchResult(
                stringPayload(payload, "productId"),
                stringPayload(payload, "bucket"),
                stringPayload(payload, "objectKey"),
                stringPayload(payload, "kind"),
                stringPayload(payload, "mission"),
                stringPayload(payload, "instrument"),
                hit.score(),
                ImageSearchResult.SearchSource.SIMILAR
        );
    }

    private String stringPayload(Map<String, Object> payload, String key) {
        if (payload == null) {
            return null;
        }

        Object value = payload.get(key);

        if (value == null) {
            return null;
        }

        return value.toString();
    }

    private int normalizeLimit(int limit) {
        if (limit <= 0) {
            return DEFAULT_LIMIT;
        }

        if (limit < MIN_LIMIT) {
            return MIN_LIMIT;
        }

        if (limit > MAX_LIMIT) {
            return MAX_LIMIT;
        }

        return limit;
    }
}
