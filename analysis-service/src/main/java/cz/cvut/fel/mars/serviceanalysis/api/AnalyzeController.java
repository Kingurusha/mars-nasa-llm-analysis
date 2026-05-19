package cz.cvut.fel.mars.serviceanalysis.api;

import cz.cvut.fel.mars.serviceanalysis.api.dto.AnalyzeRequest;
import cz.cvut.fel.mars.serviceanalysis.api.dto.AnalyzeResponse;
import cz.cvut.fel.mars.serviceanalysis.service.AnalyzeService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api")
public class AnalyzeController {
    private final AnalyzeService analyzeService;

    public AnalyzeController(AnalyzeService analyzeService) {
        this.analyzeService = analyzeService;
    }

    @PostMapping(value = "/analysis", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<AnalyzeResponse> analyzeImage(@Valid @RequestBody AnalyzeRequest request) {
        return analyzeService.analyze(request);
    }
}
