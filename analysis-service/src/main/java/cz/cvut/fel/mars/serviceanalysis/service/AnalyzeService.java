package cz.cvut.fel.mars.serviceanalysis.service;

import cz.cvut.fel.mars.serviceanalysis.api.dto.AnalyzeRequest;
import cz.cvut.fel.mars.serviceanalysis.api.dto.AnalyzeResponse;
import cz.cvut.fel.mars.serviceanalysis.client.OpenAiClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class AnalyzeService {
    private final OpenAiClient openAiClient;

    public AnalyzeService(OpenAiClient openAiClient) {
        this.openAiClient = openAiClient;
    }

    public Mono<AnalyzeResponse> analyze(AnalyzeRequest request) {
        return openAiClient.analyzeImage(
                request.image(),
                request.mimeType(),
                request.metadata(),
                request.prompt()
        );
    }
}
