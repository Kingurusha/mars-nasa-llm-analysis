package cz.cvut.fel.mars.serviceanalysis.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class ServiceDataClient {
    private final WebClient webClient;

    public ServiceDataClient(@Value("${service-data.base-url}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    public Mono<byte[]> fetchObjectBytes(String bucket, String objectKey) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/object")
                        .queryParam("bucket", bucket)
                        .queryParam("key", objectKey)
                        .build())
                .accept(MediaType.APPLICATION_OCTET_STREAM)
                .retrieve()
                .bodyToMono(byte[].class);
    }
}
