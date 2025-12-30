package cz.cvut.fel.mars.servicedata.vector;

import cz.cvut.fel.mars.servicedata.vector.dto.QdrantSearchHit;
import cz.cvut.fel.mars.servicedata.vector.dto.QdrantSearchResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class QdrantClient {
    private final RestClient restClient;
    private final String collection;

    public QdrantClient(@Value("${qdrant.base-url}") String baseUrl,
                        @Value("${qdrant.collection}") String collection) {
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

    public QdrantSearchHit searchTop1(float[] vector) {
        Map<String, Object> body = Map.of(
                "vector", vector,
                "limit", 1,
                "with_payload", true
        );

        QdrantSearchResponse resp = restClient.post()
                .uri("/collections/{collection}/points/search", collection)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(QdrantSearchResponse.class);

        if (resp == null || resp.result() == null || resp.result().isEmpty()) return null;
        return resp.result().get(0);
    }
}
