package cz.cvut.fel.mars.servicedata.infrastructure.vector;

import cz.cvut.fel.mars.servicedata.vector.dto.EmbedResponse;
import cz.cvut.fel.mars.servicedata.vector.dto.TextEmbedRequest;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class EmbeddingClient {
    private final RestClient restClient;

    public EmbeddingClient(RestClient embeddingRestClient) {
        this.restClient = embeddingRestClient;
    }

    public float[] embedImageBytes(byte[] bytes) {
        EmbedResponse resp = restClient.post()
                .uri("/embed/image-bytes")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes)
                .retrieve()
                .body(EmbedResponse.class);

        if (resp == null || resp.vector() == null) {
            throw new IllegalStateException("Embedding service returned empty image embedding response");
        }
        if (resp.dim() != 512) {
            throw new IllegalStateException("Unexpected image embedding dimension: " + resp.dim());
        }
        return resp.vector();
    }
    public float[] embedText(String text) {
        EmbedResponse resp = restClient.post()
                .uri("/embed/text")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(new TextEmbedRequest(text))
                .retrieve()
                .body(EmbedResponse.class);

        if (resp == null || resp.vector() == null) {
            throw new IllegalStateException("Embedding service returned empty text embedding response");
        }

        if (resp.dim() != 512) {
            throw new IllegalStateException("Unexpected text embedding dimension: " + resp.dim());
        }
        return resp.vector();
    }

}
