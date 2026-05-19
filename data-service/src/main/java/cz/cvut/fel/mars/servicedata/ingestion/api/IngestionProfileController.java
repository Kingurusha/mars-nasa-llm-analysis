package cz.cvut.fel.mars.servicedata.ingestion.api;

import cz.cvut.fel.mars.servicedata.common.error.ErrorResponse;
import cz.cvut.fel.mars.servicedata.ingestion.api.dto.IngestionProfileRequest;
import cz.cvut.fel.mars.servicedata.ingestion.api.dto.IngestionProfileResponse;
import cz.cvut.fel.mars.servicedata.common.error.BadRequestException;
import cz.cvut.fel.mars.servicedata.common.error.ConflictException;
import cz.cvut.fel.mars.servicedata.common.error.NotFoundException;
import cz.cvut.fel.mars.servicedata.ingestion.service.IngestionProfileService;
import cz.cvut.fel.mars.servicedata.ingestion.service.IngestionRunService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ingestion/profiles")
public class IngestionProfileController {

    private final IngestionProfileService ingestionProfileService;
    private final IngestionRunService ingestionRunService;

    public IngestionProfileController(
            IngestionProfileService ingestionProfileService,
            IngestionRunService ingestionRunService
    ) {
        this.ingestionProfileService = ingestionProfileService;
        this.ingestionRunService = ingestionRunService;
    }

    @GetMapping
    public List<IngestionProfileResponse> getProfiles() {
        return ingestionProfileService.findAllProfiles()
                .stream()
                .map(IngestionProfileResponse::from)
                .toList();
    }

    @GetMapping("/{profileKey}")
    public IngestionProfileResponse getProfile(@PathVariable String profileKey) {
        return ingestionProfileService.findByProfileKey(profileKey)
                .map(IngestionProfileResponse::from)
                .orElseThrow(() -> ingestionProfileNotFound());
    }

    @PostMapping
    public ResponseEntity<IngestionProfileResponse> createProfile(
            @RequestBody IngestionProfileRequest request
    ) {
        validateCreateProfileRequest(request);

        if (ingestionProfileService.existsByProfileKey(request.profileKey())) {
            throw new ConflictException(
                    "Ingestion profile already exists",
                    "INGESTION_PROFILE_ALREADY_EXISTS"
            );
        }

        IngestionProfileResponse response = IngestionProfileResponse.from(
                ingestionProfileService.createProfile(request)
        );

        return ResponseEntity.status(201).body(response);
    }

    @PutMapping("/{profileKey}")
    public IngestionProfileResponse updateProfile(
            @PathVariable String profileKey,
            @RequestBody IngestionProfileRequest request
    ) {
        if (request == null) {
            throw new BadRequestException(
                    "Request body must not be empty",
                    "INVALID_INGESTION_PROFILE"
            );
        }

        return ingestionProfileService.updateProfile(profileKey, request)
                .map(IngestionProfileResponse::from)
                .orElseThrow(() -> ingestionProfileNotFound());
    }

    @PostMapping("/{profileKey}/pause")
    public IngestionProfileResponse pauseProfile(@PathVariable String profileKey) {
        return ingestionProfileService.setEnabled(profileKey, false)
                .map(IngestionProfileResponse::from)
                .orElseThrow(() -> ingestionProfileNotFound());
    }

    @PostMapping("/{profileKey}/resume")
    public IngestionProfileResponse resumeProfile(@PathVariable String profileKey) {
        return ingestionProfileService.setEnabled(profileKey, true)
                .map(IngestionProfileResponse::from)
                .orElseThrow(() -> ingestionProfileNotFound());
    }

    @PostMapping("/{profileKey}/run")
    public ResponseEntity<ErrorResponse> runProfile(@PathVariable String profileKey) {
        if (ingestionProfileService.findByProfileKey(profileKey).isEmpty()) {
            throw ingestionProfileNotFound();
        }

        ingestionProfileService.setEnabled(profileKey, true);

        boolean started = ingestionRunService.tryRunProfileAsync(profileKey);

        if (!started) {
            throw ingestionAlreadyRunning();
        }

        return ResponseEntity.accepted().body(
                new ErrorResponse(
                        "Ingestion profile run started",
                        "INGESTION_PROFILE_RUN_STARTED"
                )
        );
    }

    @PostMapping("/run-all")
    public ResponseEntity<ErrorResponse> runAllProfiles() {
        boolean started = ingestionRunService.tryRunAllProfilesAsync();

        if (!started) {
            throw ingestionAlreadyRunning();
        }

        return ResponseEntity.accepted().body(
                new ErrorResponse(
                        "Ingestion run for all enabled profiles started",
                        "INGESTION_RUN_ALL_STARTED"
                )
        );
    }

    @PostMapping("/pause-all")
    public List<IngestionProfileResponse> pauseAllProfiles() {
        return ingestionProfileService.setAllEnabled(false)
                .stream()
                .map(IngestionProfileResponse::from)
                .toList();
    }

    @GetMapping("/run-status")
    public ErrorResponse getRunStatus() {
        boolean running = ingestionRunService.isRunning();

        return new ErrorResponse(
                running
                        ? "Ingestion is running: " + ingestionRunService.getCurrentRunDescription()
                        : "Ingestion is not running",
                running
                        ? "INGESTION_RUNNING"
                        : "INGESTION_IDLE"
        );
    }

    private void validateCreateProfileRequest(IngestionProfileRequest request) {
        if (request == null || request.profileKey() == null || request.profileKey().isBlank()) {
            throw new BadRequestException(
                    "profileKey must not be blank",
                    "INVALID_INGESTION_PROFILE"
            );
        }
    }

    private NotFoundException ingestionProfileNotFound() {
        return new NotFoundException(
                "Ingestion profile not found",
                "INGESTION_PROFILE_NOT_FOUND"
        );
    }

    private ConflictException ingestionAlreadyRunning() {
        return new ConflictException(
                "Another ingestion run is already active: "
                        + ingestionRunService.getCurrentRunDescription(),
                "INGESTION_ALREADY_RUNNING"
        );
    }
}
