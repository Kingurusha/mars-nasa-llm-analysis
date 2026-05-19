package cz.cvut.fel.mars.servicedata.catalog.service;

import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObject;
import cz.cvut.fel.mars.servicedata.catalog.repository.StoredObjectRepository;
import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageSearchResult;
import cz.cvut.fel.mars.servicedata.infrastructure.vector.EmbeddingClient;
import cz.cvut.fel.mars.servicedata.infrastructure.vector.QdrantClient;
import cz.cvut.fel.mars.servicedata.vector.qdrant.dto.QdrantSearchHit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ImageSearchService {
    private static final int DEFAULT_LIMIT = 3;
    private static final int MIN_LIMIT = 3;
    private static final int MAX_LIMIT = 10;
    private final EmbeddingClient embeddingClient;
    private final QdrantClient qdrantClient;
    private final StoredObjectRepository storedObjectRepository;

    public ImageSearchService(EmbeddingClient embeddingClient, QdrantClient qdrantClient, StoredObjectRepository storedObjectRepository) {
        this.embeddingClient = embeddingClient;
        this.qdrantClient = qdrantClient;
        this.storedObjectRepository = storedObjectRepository;
    }

    @Transactional(readOnly = true)
    public List<ImageSearchResult> search(String query, String mission, String instrument, int limit) {
        int normalizedLimit = normalizeLimit(limit);
        String normalizedMission = normalizeNullableText(mission);
        String normalizedInstrument = normalizeNullableText(instrument);

        if (query == null || query.isBlank()) {
            return searchRandomByMetadata(
                    normalizedMission,
                    normalizedInstrument,
                    normalizedLimit
            );
        }

        return searchSemantic(
                query,
                normalizedMission,
                normalizedInstrument,
                normalizedLimit
        );
    }

    private List<ImageSearchResult> searchSemantic(
            String query,
            String mission,
            String instrument,
            int limit
    ) {
        float[] vector = embeddingClient.embedText(query);

        return qdrantClient.search(vector, mission, instrument, limit)
                .stream()
                .map(this::mapQdrantHit)
                .toList();
    }

    private List<ImageSearchResult> searchRandomByMetadata(
            String mission,
            String instrument,
            int limit
    ) {
        return storedObjectRepository.findRandomStoredBrowseObjects(
                        mission,
                        instrument,
                        limit
                )
                .stream()
                .map(this::mapStoredObject)
                .toList();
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
                ImageSearchResult.SearchSource.SEMANTIC
        );
    }

    private ImageSearchResult mapStoredObject(StoredObject storedObject) {
        return new ImageSearchResult(
                storedObject.getAtlasProduct().getProductId(),
                storedObject.getBucket(),
                storedObject.getObjectKey(),
                storedObject.getKind().name(),
                storedObject.getAtlasProduct().getAtlasMissionName(),
                storedObject.getAtlasProduct().getInstrumentId(),
                null,
                ImageSearchResult.SearchSource.RANDOM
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

    private String normalizeNullableText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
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
