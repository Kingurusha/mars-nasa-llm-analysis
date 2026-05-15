package cz.cvut.fel.mars.servicedata.api.controller;

import cz.cvut.fel.mars.servicedata.service.StoredObjectService;
import cz.cvut.fel.mars.servicedata.vector.ImageSearchService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    @GetMapping("/object")
    public ResponseEntity<byte[]> getObject(
            @RequestParam("bucket") String bucket,
            @RequestParam("key") String key
    ) {
        if (bucket == null || bucket.isBlank() || key == null || key.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        StoredObjectService.ObjectData obj = storedObjectService.getObjectBytes(bucket, key);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(obj.contentType()))
                .body(obj.bytes());
    }
}
