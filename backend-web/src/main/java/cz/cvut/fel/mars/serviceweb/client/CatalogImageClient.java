package cz.cvut.fel.mars.serviceweb.client;

import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageDetails;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageFileResponse;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageFilterOptions;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageSearchRequest;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageSearchResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class CatalogImageClient {

    private static final String SERVICE_NAME = "catalog-service";

    private final RestClient catalogRestClient;

    public CatalogImageClient(
            @Qualifier("catalogRestClient") RestClient catalogRestClient
    ) {
        this.catalogRestClient = catalogRestClient;
    }

    public List<ImageSearchResult> searchImages(ImageSearchRequest request) {
        return catalogRestClient
                .post()
                .uri("/search")
                .contentType(MediaType.APPLICATION_JSON)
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
                .body(new ParameterizedTypeReference<List<ImageSearchResult>>() {});
    }

    public ImageDetails getImageDetails(String imageId) {
        return catalogRestClient
                .get()
                .uri("/{imageId}", imageId)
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
                .body(ImageDetails.class);
    }

    public List<ImageSearchResult> getSimilarImages(String imageId, int limit) {
        return catalogRestClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path("/{imageId}/similar")
                        .queryParam("limit", limit)
                        .build(imageId)
                )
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
                .body(new ParameterizedTypeReference<List<ImageSearchResult>>() {});
    }

    public ImageFilterOptions getFilterOptions() {
        return catalogRestClient
                .get()
                .uri("/filter-options")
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
                .body(ImageFilterOptions.class);
    }

    public ImageFileResponse getImageFile(String imageId) {
        ResponseEntity<byte[]> response = catalogRestClient
                .get()
                .uri("/{imageId}/file", imageId)
                .accept(MediaType.ALL)
                .retrieve()
                .onStatus(
                        status -> status.is4xxClientError() || status.is5xxServerError(),
                        (requestSpec, errorResponse) -> {
                            throw new ExternalServiceException(
                                    SERVICE_NAME,
                                    errorResponse.getStatusCode(),
                                    new String(errorResponse.getBody().readAllBytes())
                            );
                        }
                )
                .toEntity(byte[].class);

        MediaType contentType = response.getHeaders().getContentType();

        if (contentType == null) {
            contentType = MediaType.APPLICATION_OCTET_STREAM;
        }

        Long contentLength = response.getHeaders().getContentLength();

        if (contentLength < 0) {
            contentLength = null;
        }

        return new ImageFileResponse(
                response.getBody(),
                contentType,
                contentLength
        );
    }
}
