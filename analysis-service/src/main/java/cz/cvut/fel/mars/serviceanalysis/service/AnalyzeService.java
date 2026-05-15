package cz.cvut.fel.mars.serviceanalysis.service;

import cz.cvut.fel.mars.serviceanalysis.client.OpenAiClient;
import cz.cvut.fel.mars.serviceanalysis.client.ServiceDataClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class AnalyzeService {
    private final ServiceDataClient serviceDataClient;
    private final OpenAiClient openAiClient;

    public AnalyzeService(ServiceDataClient serviceDataClient, OpenAiClient openAiClient) {
        this.serviceDataClient = serviceDataClient;
        this.openAiClient = openAiClient;
    }

    public Mono<String> analyze(String bucket, String objectKey, String question) {
        return serviceDataClient.fetchObjectBytes(bucket, objectKey).flatMap(bytes -> openAiClient.analyzeImage(bytes, question));
    }
}
