package cz.cvut.fel.mars.serviceweb.service;


import cz.cvut.fel.mars.serviceweb.common.mapper.CollectionMapper;
import cz.cvut.fel.mars.serviceweb.controller.dto.collection.*;
import cz.cvut.fel.mars.serviceweb.domain.CollectionImage;
import cz.cvut.fel.mars.serviceweb.repository.CollectionImageRepository;
import cz.cvut.fel.mars.serviceweb.domain.UserCollection;
import cz.cvut.fel.mars.serviceweb.repository.UserCollectionRepository;
import cz.cvut.fel.mars.serviceweb.controller.dto.image.ImageDetails;
import cz.cvut.fel.mars.serviceweb.service.ImageFacadeService;
import cz.cvut.fel.mars.serviceweb.domain.AppUser;
import cz.cvut.fel.mars.serviceweb.repository.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.*;

@Service
public class CollectionService {

    private final UserCollectionRepository collectionRepository;
    private final CollectionImageRepository collectionImageRepository;
    private final AppUserRepository appUserRepository;
    private final ImageFacadeService imageFacadeService;
    private final CollectionMapper collectionMapper;

    public CollectionService(
            UserCollectionRepository collectionRepository,
            CollectionImageRepository collectionImageRepository,
            AppUserRepository appUserRepository,
            ImageFacadeService imageFacadeService,
            CollectionMapper collectionMapper
    ) {
        this.collectionRepository = collectionRepository;
        this.collectionImageRepository = collectionImageRepository;
        this.appUserRepository = appUserRepository;
        this.imageFacadeService = imageFacadeService;
        this.collectionMapper = collectionMapper;
    }

    @Transactional(readOnly = true)
    public List<CollectionSummaryResponse> findAllForUser(UUID userId) {
        return collectionRepository.findAllByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(collectionMapper::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public CollectionDetailsResponse getDetails(UUID userId, UUID collectionId) {
        UserCollection collection = collectionRepository.findWithImagesByIdAndUserId(collectionId, userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Collection not found"));

        return collectionMapper.toDetails(collection);
    }

    @Transactional
    public CollectionDetailsResponse create(UUID userId, CreateCollectionRequest request) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "User not found"));

        UserCollection collection = new UserCollection(
                user,
                request.name(),
                request.description()
        );

        UserCollection saved = collectionRepository.save(collection);

        return collectionMapper.toDetails(saved);
    }

    @Transactional
    public CollectionDetailsResponse update(
            UUID userId,
            UUID collectionId,
            UpdateCollectionRequest request
    ) {
        UserCollection collection = collectionRepository.findWithImagesByIdAndUserId(collectionId, userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Collection not found"));

        collection.update(request.name(), request.description());

        return collectionMapper.toDetails(collection);
    }

    @Transactional
    public void delete(UUID userId, UUID collectionId) {
        UserCollection collection = collectionRepository.findByIdAndUserId(collectionId, userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Collection not found"));

        collectionRepository.delete(collection);
    }

    @Transactional
    public CollectionDetailsResponse addImage(
            UUID userId,
            UUID collectionId,
            AddImageToCollectionRequest request
    ) {
        UserCollection collection = collectionRepository.findWithImagesByIdAndUserId(collectionId, userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Collection not found"));

        if (collectionImageRepository.existsByCollectionIdAndImageId(collectionId, request.imageId())) {
            throw new ResponseStatusException(CONFLICT, "Image is already in this collection");
        }

        ImageDetails details = imageFacadeService.getImageDetails(request.imageId());

        String imageFileUrl = buildImageFileUrl(details.productId());

        CollectionImage collectionImage = new CollectionImage(
                details.productId(),
                details.mission(),
                details.instrument(),
                details.target(),
                details.thumbnailUrl(),
                details.browseUrl(),
                imageFileUrl
        );

        collection.addImage(collectionImage);

        return collectionMapper.toDetails(collection);
    }

    @Transactional
    public void removeImage(UUID userId, UUID collectionId, String imageId) {
        UserCollection collection = collectionRepository.findWithImagesByIdAndUserId(collectionId, userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Collection not found"));

        CollectionImage image = collectionImageRepository.findByCollectionIdAndImageId(collectionId, imageId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Image not found in collection"));

        collection.removeImage(image);
    }

    private String buildImageFileUrl(String imageId) {
        return ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/v1/images/{imageId}/file")
                .buildAndExpand(imageId)
                .toUriString();
    }
}
