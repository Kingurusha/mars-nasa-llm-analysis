package cz.cvut.fel.mars.serviceweb.client;

import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.ExternalAnalyzeRequest;
import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.ExternalAnalyzeResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AnalysisClient {

    private static final String SERVICE_NAME = "analysis-service";

    private final RestClient analysisRestClient;

    public AnalysisClient(
            @Qualifier("analysisRestClient") RestClient analysisRestClient
    ) {
        this.analysisRestClient = analysisRestClient;
    }

    public ExternalAnalyzeResponse analyze(ExternalAnalyzeRequest request) {
        return analysisRestClient
                .post()
                .uri("/analysis")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(
                        status -> status.is4xxClientError() || status.is5xxServerError(),
                        (requestSpec, response) -> {
                            throw new ExternalServiceException(
                                    SERVICE_NAME,
                                    response.getStatusCode(),
                                    new String(response.getBody().readAllBytes())
                            );
                        }
                )
                .body(ExternalAnalyzeResponse.class);
    }
}
