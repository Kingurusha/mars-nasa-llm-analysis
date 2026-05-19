package cz.cvut.fel.mars.servicedata.vector.service;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.common.util.UuidV5;
import cz.cvut.fel.mars.servicedata.infrastructure.vector.EmbeddingClient;
import cz.cvut.fel.mars.servicedata.infrastructure.vector.QdrantClient;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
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

    public void indexProductImage(
            AtlasProduct atlasProduct,
            byte[] imageBytes,
            String bucket,
            String objectKey,
            StoredObjectKind kind
    ) {
        UUID pointId = UuidV5.fromName(UuidV5.NAMESPACE_ATLAS, atlasProduct.getProductId());

        float[] vector = embeddingClient.embedImageBytes(imageBytes);

        Map<String, Object> payload = buildPayload(atlasProduct, bucket, objectKey, kind);

        qdrantClient.upsert(pointId, vector, payload);
    }

    private Map<String, Object> buildPayload(
            AtlasProduct atlasProduct,
            String bucket,
            String objectKey,
            StoredObjectKind kind
    ) {
        Map<String, Object> payload = new LinkedHashMap<>();

        putIfPresent(payload, "productId", atlasProduct.getProductId());
        putIfPresent(payload, "bucket", bucket);
        putIfPresent(payload, "objectKey", objectKey);
        putIfPresent(payload, "kind", kind.name());

        putIfPresent(payload, "mission", atlasProduct.getAtlasMissionName());
        putIfPresent(payload, "spacecraft", atlasProduct.getAtlasSpacecraftName());

        putIfPresent(payload, "instrument", atlasProduct.getInstrumentId());
        putIfPresent(payload, "instrumentHost", atlasProduct.getInstrumentHostId());

        return payload;
    }

    private void putIfPresent(Map<String, Object> payload, String key, String value) {
        if (value != null && !value.isBlank()) {
            payload.put(key, value);
        }
    }
}
