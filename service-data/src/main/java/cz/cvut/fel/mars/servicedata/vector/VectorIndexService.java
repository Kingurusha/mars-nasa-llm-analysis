package cz.cvut.fel.mars.servicedata.vector;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class VectorIndexService {

    private final EmbeddingClient embeddingClient;
    private final QdrantClient qdrantClient;

    public VectorIndexService(EmbeddingClient embeddingClient, QdrantClient qdrantClient) {
        this.embeddingClient = embeddingClient;
        this.qdrantClient = qdrantClient;
    }
    public void indexProductImage(String productId, byte[] imageBytes, String filename,
                                  String bucket, String objectKey, String kind) {

        UUID pointId = UuidV5.fromName(UuidV5.NAMESPACE_ATLAS, productId);

        float[] vector = embeddingClient.embedImageBytes(imageBytes);

        Map<String, Object> payload = Map.of(
                "productId", productId,
                "bucket", bucket,
                "objectKey", objectKey,
                "kind", kind
        );

        qdrantClient.upsert(pointId, vector, payload);
    }
}
