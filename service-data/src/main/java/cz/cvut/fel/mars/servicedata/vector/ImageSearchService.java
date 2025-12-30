package cz.cvut.fel.mars.servicedata.vector;

import cz.cvut.fel.mars.servicedata.vector.dto.QdrantSearchHit;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class ImageSearchService {
    private final EmbeddingClient embeddingClient;
    private final QdrantClient qdrantClient;

    public ImageSearchService(EmbeddingClient embeddingClient, QdrantClient qdrantClient) {
        this.embeddingClient = embeddingClient;
        this.qdrantClient = qdrantClient;
    }

    public Map<String, Object> findBest(String query) {
        float[] vector = embeddingClient.embedText(query);
        QdrantSearchHit hit = qdrantClient.searchTop1(vector);
        return hit == null ? null : hit.payload();
    }
}

