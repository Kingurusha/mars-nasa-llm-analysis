package cz.cvut.fel.mars.servicedata.catalog.service;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObject;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectStatus;
import cz.cvut.fel.mars.servicedata.catalog.repository.AtlasProductRepository;
import cz.cvut.fel.mars.servicedata.catalog.repository.StoredObjectRepository;
import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageFileData;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ImageFileService {

    private final AtlasProductRepository atlasProductRepository;
    private final StoredObjectRepository storedObjectRepository;
    private final StoredObjectService storedObjectService;

    public ImageFileService(AtlasProductRepository atlasProductRepository,
            StoredObjectRepository storedObjectRepository,
            StoredObjectService storedObjectService
    ) {
        this.atlasProductRepository = atlasProductRepository;
        this.storedObjectRepository = storedObjectRepository;
        this.storedObjectService = storedObjectService;
    }

    @Transactional(readOnly = true)
    public Optional<ImageFileData> findBrowseFileByProductId(String productId) {
        if (productId == null || productId.isBlank()) {
            return Optional.empty();
        }

        Optional<AtlasProduct> product = atlasProductRepository.findByProductId(productId.trim());

        if (product.isEmpty()) {
            return Optional.empty();
        }

        Optional<StoredObject> browseObject = storedObjectRepository
                .findByAtlasProductAndKind(product.get(), StoredObjectKind.BROWSE)
                .filter(storedObject -> storedObject.getStatus() == StoredObjectStatus.STORED);

        if (browseObject.isEmpty()) {
            return Optional.empty();
        }

        StoredObject storedObject = browseObject.get();

        StoredObjectService.ObjectData objectData = storedObjectService.getObjectBytes(
                storedObject.getBucket(),
                storedObject.getObjectKey()
        );

        return Optional.of(
                new ImageFileData(
                        objectData.bytes(),
                        normalizeImageContentType(objectData.contentType())
                )
        );
    }

    private String normalizeImageContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return "application/octet-stream";
        }

        String normalized = contentType.toLowerCase();

        if (normalized.contains("jpeg") || normalized.contains("jpg")) {
            return "image/jpeg";
        }

        if (normalized.contains("png")) {
            return "image/png";
        }

        if (normalized.contains("webp")) {
            return "image/webp";
        }

        if (normalized.contains("gif")) {
            return "image/gif";
        }

        return contentType;
    }
}
