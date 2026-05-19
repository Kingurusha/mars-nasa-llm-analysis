package cz.cvut.fel.mars.serviceweb.service;

import cz.cvut.fel.mars.serviceweb.client.CatalogImageClient;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageDetails;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageFileResponse;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageFilterOptions;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageSearchRequest;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageSearchResult;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ImageFacadeService {

    private static final int DEFAULT_SEARCH_LIMIT = 3;
    private static final int DEFAULT_SIMILAR_LIMIT = 5;

    private final CatalogImageClient catalogImageClient;

    public ImageFacadeService(CatalogImageClient catalogImageClient) {
        this.catalogImageClient = catalogImageClient;
    }

    public List<ImageSearchResult> searchImages(ImageSearchRequest request) {
        ImageSearchRequest safeRequest = request == null
                ? new ImageSearchRequest(null, null, null, DEFAULT_SEARCH_LIMIT)
                : request.withDefaultLimit(DEFAULT_SEARCH_LIMIT);

        return catalogImageClient.searchImages(safeRequest);
    }

    public ImageDetails getImageDetails(String imageId) {
        return catalogImageClient.getImageDetails(imageId);
    }

    public List<ImageSearchResult> getSimilarImages(String imageId, Integer limit) {
        int safeLimit = limit == null ? DEFAULT_SIMILAR_LIMIT : limit;
        return catalogImageClient.getSimilarImages(imageId, safeLimit);
    }

    public ImageFilterOptions getFilterOptions() {
        return catalogImageClient.getFilterOptions();
    }

    public ImageFileResponse getImageFile(String imageId) {
        return catalogImageClient.getImageFile(imageId);
    }
}
