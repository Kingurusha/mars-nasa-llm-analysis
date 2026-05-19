package cz.cvut.fel.mars.serviceweb.controller;

import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.AnalyzeImageRequest;
import cz.cvut.fel.mars.serviceweb.controller.dto.analyze.AnalysisRecordResponse;
import cz.cvut.fel.mars.serviceweb.security.AppUserPrincipal;
import cz.cvut.fel.mars.serviceweb.service.AnalysisFacadeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analysis")
public class AnalysisController {

    private final AnalysisFacadeService analysisFacadeService;

    public AnalysisController(AnalysisFacadeService analysisFacadeService) {
        this.analysisFacadeService = analysisFacadeService;
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public AnalysisRecordResponse analyzeImage(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @Valid @RequestBody AnalyzeImageRequest request
    ) {
        return analysisFacadeService.analyzeImage(
                principal.getId(),
                request
        );
    }

    @GetMapping
    public List<AnalysisRecordResponse> findAllMyAnalysisRecords(
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        return analysisFacadeService.findAllForUser(principal.getId());
    }

    @GetMapping("/{recordId}")
    public AnalysisRecordResponse getMyAnalysisRecord(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable UUID recordId
    ) {
        return analysisFacadeService.getByIdForUser(
                principal.getId(),
                recordId
        );
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{recordId}")
    public void deleteMyAnalysisRecord(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable UUID recordId
    ) {
        analysisFacadeService.deleteForUser(
                principal.getId(),
                recordId
        );
    }
}
