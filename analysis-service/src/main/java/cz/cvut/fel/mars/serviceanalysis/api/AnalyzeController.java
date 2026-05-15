package cz.cvut.fel.mars.serviceanalysis.api;

import cz.cvut.fel.mars.serviceanalysis.api.dto.AnalyzeRequest;
import cz.cvut.fel.mars.serviceanalysis.api.dto.AnalyzeResponse;
import cz.cvut.fel.mars.serviceanalysis.service.AnalyzeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api")
public class AnalyzeController {
    private final AnalyzeService analyzeService;

    public AnalyzeController(AnalyzeService analyzeService) {
        this.analyzeService = analyzeService;
    }

    @PostMapping(value = "/analyze", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<AnalyzeResponse>> analyzeImage(@RequestBody AnalyzeRequest req) {
        if(req == null || req.bucket().isBlank() || req.objectKey().isBlank() || req.question().isBlank()) {
            return Mono.just(new ResponseEntity<>(HttpStatus.BAD_REQUEST));
        }
        return analyzeService.analyze(req.bucket(), req.objectKey(), req.question())
                .map(text -> ResponseEntity.ok(new AnalyzeResponse(text)));
    }
}
