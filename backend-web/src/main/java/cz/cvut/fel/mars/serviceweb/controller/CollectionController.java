package cz.cvut.fel.mars.serviceweb.controller;

import cz.cvut.fel.mars.serviceweb.controller.dto.collection.*;
import cz.cvut.fel.mars.serviceweb.security.AppUserPrincipal;
import cz.cvut.fel.mars.serviceweb.service.CollectionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/collections")
public class CollectionController {

    private final CollectionService collectionService;

    public CollectionController(CollectionService collectionService) {
        this.collectionService = collectionService;
    }

    @GetMapping
    public List<CollectionSummaryResponse> findAll(
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        return collectionService.findAllForUser(principal.getId());
    }

    @GetMapping("/{collectionId}")
    public CollectionDetailsResponse getDetails(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable UUID collectionId
    ) {
        return collectionService.getDetails(principal.getId(), collectionId);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public CollectionDetailsResponse create(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @Valid @RequestBody CreateCollectionRequest request
    ) {
        return collectionService.create(principal.getId(), request);
    }

    @PutMapping("/{collectionId}")
    public CollectionDetailsResponse update(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable UUID collectionId,
            @Valid @RequestBody UpdateCollectionRequest request
    ) {
        return collectionService.update(principal.getId(), collectionId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{collectionId}")
    public void delete(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable UUID collectionId
    ) {
        collectionService.delete(principal.getId(), collectionId);
    }

    @PostMapping("/{collectionId}/images")
    public CollectionDetailsResponse addImage(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable UUID collectionId,
            @Valid @RequestBody AddImageToCollectionRequest request
    ) {
        return collectionService.addImage(principal.getId(), collectionId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{collectionId}/images/{imageId}")
    public void removeImage(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable UUID collectionId,
            @PathVariable String imageId
    ) {
        collectionService.removeImage(principal.getId(), collectionId, imageId);
    }
}
