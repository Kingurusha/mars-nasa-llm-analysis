package cz.cvut.fel.mars.servicedata.api.controller;

import cz.cvut.fel.mars.servicedata.service.StoredObjectService;
import cz.cvut.fel.mars.servicedata.vector.ImageSearchService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class SearchController {
    private final ImageSearchService imageSearchService;
    private final StoredObjectService storedObjectService;

    public SearchController(ImageSearchService imageSearchService, StoredObjectService storedObjectService) {
        this.imageSearchService = imageSearchService;
        this.storedObjectService = storedObjectService;
    }

    public record SearchRequest(String query) {}

    @PostMapping("/search")
    public ResponseEntity<byte[]> search(@RequestBody SearchRequest req) {
        if (req == null || req.query() == null || req.query().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        Map<String, Object> payload = imageSearchService.findBest(req.query());
        if (payload == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        String bucket = (String) payload.get("bucket");
        String objectKey = (String) payload.get("objectKey");

        StoredObjectService.ObjectData obj = storedObjectService.getObjectBytes(bucket, objectKey);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(obj.contentType()))
                .body(obj.bytes());
    }
}
