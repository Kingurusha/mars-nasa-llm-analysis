package cz.cvut.fel.mars.servicedata.catalog.api;

import cz.cvut.fel.mars.servicedata.catalog.service.*;
import cz.cvut.fel.mars.servicedata.common.error.NotFoundException;
import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageDetails;
import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageFileData;
import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageFilterOptions;
import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageSearchRequest;
import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageSearchResult;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final ImageFilterOptionsService imageFilterOptionsService;
    private final ImageDetailsService imageDetailsService;
    private final ImageFileService imageFileService;
    private final SimilarImagesService similarImagesService;
    private final ImageSearchService imageSearchService;

    public ImageController(
            ImageFilterOptionsService imageFilterOptionsService,
            ImageDetailsService imageDetailsService,
            ImageFileService imageFileService,
            SimilarImagesService similarImagesService,
            ImageSearchService imageSearchService
    ) {
        this.imageFilterOptionsService = imageFilterOptionsService;
        this.imageDetailsService = imageDetailsService;
        this.imageFileService = imageFileService;
        this.similarImagesService = similarImagesService;
        this.imageSearchService = imageSearchService;
    }

    @GetMapping("/filter-options")
    public ImageFilterOptions getFilterOptions() {
        return imageFilterOptionsService.getFilterOptions();
    }

    @GetMapping("/{imageId}")
    public ImageDetails getImageDetails(@PathVariable String imageId) {
        return imageDetailsService.findByProductId(imageId)
                .orElseThrow(() -> new NotFoundException(
                        "Image not found",
                        "IMAGE_NOT_FOUND"
                ));
    }

    @GetMapping("/{imageId}/file")
    public ResponseEntity<byte[]> getImageFile(@PathVariable String imageId) {
        ImageFileData imageFileData = imageFileService.findBrowseFileByProductId(imageId)
                .orElseThrow(() -> new NotFoundException(
                        "Image file not found",
                        "IMAGE_FILE_NOT_FOUND"
                ));

        return buildImageFileResponse(imageFileData);
    }

    @GetMapping("/{imageId}/similar")
    public List<ImageSearchResult> getSimilarImages(
            @PathVariable String imageId,
            @RequestParam(defaultValue = "5") int limit
    ) {
        return similarImagesService.findSimilarByProductId(imageId, limit)
                .orElseThrow(() -> new NotFoundException(
                        "Image file not found",
                        "IMAGE_FILE_NOT_FOUND"
                ));
    }

    @PostMapping("/search")
    public List<ImageSearchResult> searchImages(
            @RequestBody(required = false) ImageSearchRequest request
    ) {
        ImageSearchRequest safeRequest = request == null
                ? new ImageSearchRequest(null, null, null, null)
                : request;

        int limit = safeRequest.limit() == null ? 3 : safeRequest.limit();

        return imageSearchService.search(
                safeRequest.query(),
                safeRequest.mission(),
                safeRequest.instrument(),
                limit
        );
    }

    private ResponseEntity<byte[]> buildImageFileResponse(ImageFileData imageFileData) {
        MediaType mediaType = parseMediaType(imageFileData.contentType());

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                .contentType(mediaType)
                .body(imageFileData.bytes());
    }

    private MediaType parseMediaType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }

        try {
            return MediaType.parseMediaType(contentType);
        } catch (Exception e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
