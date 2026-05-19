package cz.cvut.fel.mars.servicedata.infrastructure.vector;

import cz.cvut.fel.mars.servicedata.vector.qdrant.dto.QdrantSearchHit;
import cz.cvut.fel.mars.servicedata.vector.qdrant.dto.QdrantSearchResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class QdrantClient {

    private static final int DEFAULT_LIMIT = 3;
    private static final int MIN_LIMIT = 1;
    private static final int MAX_LIMIT = 10;

    private final RestClient restClient;
    private final String collection;

    public QdrantClient(
            @Value("${qdrant.base-url}") String baseUrl,
            @Value("${qdrant.collection}") String collection
    ) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.collection = collection;
    }

    public void upsert(UUID id, float[] vector, Map<String, Object> payload) {
        Map<String, Object> body = Map.of(
                "points", List.of(
                        Map.of(
                                "id", id.toString(),
                                "vector", vector,
                                "payload", payload
                        )
                )
        );

        restClient.put()
                .uri("/collections/{collection}/points", collection)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    public List<QdrantSearchHit> search(
            float[] vector,
            String mission,
            String instrument,
            int limit
    ) {
        Map<String, Object> body = new LinkedHashMap<>();

        body.put("vector", vector);
        body.put("limit", normalizeLimit(limit));
        body.put("with_payload", true);

        Map<String, Object> filter = buildSearchFilter(mission, instrument);
        if (!filter.isEmpty()) {
            body.put("filter", filter);
        }

        return executeSearch(body);
    }

    public List<QdrantSearchHit> searchSimilar(
            float[] vector,
            String excludeProductId,
            int limit
    ) {
        Map<String, Object> body = new LinkedHashMap<>();

        body.put("vector", vector);
        body.put("limit", normalizeLimit(limit));
        body.put("with_payload", true);

        Map<String, Object> filter = buildExcludeProductFilter(excludeProductId);
        if (!filter.isEmpty()) {
            body.put("filter", filter);
        }

        return executeSearch(body);
    }

    private List<QdrantSearchHit> executeSearch(Map<String, Object> body) {
        QdrantSearchResponse response = restClient.post()
                .uri("/collections/{collection}/points/search", collection)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(QdrantSearchResponse.class);

        if (response == null || response.result() == null) {
            return List.of();
        }

        return response.result();
    }

    private Map<String, Object> buildSearchFilter(String mission, String instrument) {
        List<Map<String, Object>> must = new ArrayList<>();

        addExactMatchFilter(must, "mission", mission);
        addExactMatchFilter(must, "instrument", instrument);

        if (must.isEmpty()) {
            return Map.of();
        }

        return Map.of("must", must);
    }

    private Map<String, Object> buildExcludeProductFilter(String excludeProductId) {
        if (excludeProductId == null || excludeProductId.isBlank()) {
            return Map.of();
        }

        return Map.of(
                "must_not",
                List.of(
                        Map.of(
                                "key", "productId",
                                "match", Map.of("value", excludeProductId)
                        )
                )
        );
    }

    private void addExactMatchFilter(
            List<Map<String, Object>> must,
            String key,
            String value
    ) {
        if (value == null || value.isBlank()) {
            return;
        }

        must.add(
                Map.of(
                        "key", key,
                        "match", Map.of("value", value)
                )
        );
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
