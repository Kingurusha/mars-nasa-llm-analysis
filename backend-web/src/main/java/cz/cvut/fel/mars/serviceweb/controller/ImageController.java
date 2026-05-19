package cz.cvut.fel.mars.serviceweb.controller;

import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageDetails;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageFileResponse;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageFilterOptions;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageSearchRequest;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageSearchResult;
import cz.cvut.fel.mars.serviceweb.service.ImageFacadeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/images")
public class ImageController {

    private final ImageFacadeService imageFacadeService;

    public ImageController(ImageFacadeService imageFacadeService) {
        this.imageFacadeService = imageFacadeService;
    }

    /**
     * Search planetary images.
     *
     * Frontend:
     * POST /api/v1/images/search
     */
    @PostMapping("/search")
    public ResponseEntity<List<ImageSearchResult>> searchImages(
            @Valid @RequestBody(required = false) ImageSearchRequest request
    ) {
        List<ImageSearchResult> results = imageFacadeService.searchImages(request);
        return ResponseEntity.ok(results);
    }

    /**
     * Get image details.
     *
     * Frontend:
     * GET /api/v1/images/{imageId}
     */
    @GetMapping("/{imageId}")
    public ResponseEntity<ImageDetails> getImageDetails(
            @PathVariable String imageId
    ) {
        ImageDetails details = imageFacadeService.getImageDetails(imageId);
        return ResponseEntity.ok(details);
    }

    /**
     * Get similar images.
     *
     * Frontend:
     * GET /api/v1/images/{imageId}/similar?limit=5
     */
    @GetMapping("/{imageId}/similar")
    public ResponseEntity<List<ImageSearchResult>> getSimilarImages(
            @PathVariable String imageId,

            @RequestParam(required = false)
            @Min(1)
            @Max(100)
            Integer limit
    ) {
        List<ImageSearchResult> results = imageFacadeService.getSimilarImages(imageId, limit);
        return ResponseEntity.ok(results);
    }

    /**
     * Get search filter options.
     *
     * Frontend:
     * GET /api/v1/images/filter-options
     */
    @GetMapping("/filter-options")
    public ResponseEntity<ImageFilterOptions> getFilterOptions() {
        ImageFilterOptions options = imageFacadeService.getFilterOptions();
        return ResponseEntity.ok(options);
    }

    /**
     * Serve image file.
     *
     * Frontend:
     * GET /api/v1/images/{imageId}/file
     */
    @GetMapping("/{imageId}/file")
    public ResponseEntity<byte[]> getImageFile(
            @PathVariable String imageId
    ) {
        ImageFileResponse fileResponse = imageFacadeService.getImageFile(imageId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(fileResponse.contentType());

        if (fileResponse.contentLength() != null) {
            headers.setContentLength(fileResponse.contentLength());
        }

        headers.setContentDisposition(
                ContentDisposition.inline()
                        .filename(imageId)
                        .build()
        );

        return ResponseEntity
                .ok()
                .headers(headers)
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .body(fileResponse.content());
    }
}
