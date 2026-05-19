package cz.cvut.fel.mars.servicedata.catalog.service;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObject;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectStatus;
import cz.cvut.fel.mars.servicedata.catalog.repository.AtlasProductRepository;
import cz.cvut.fel.mars.servicedata.catalog.repository.StoredObjectRepository;
import cz.cvut.fel.mars.servicedata.catalog.api.dto.ImageDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ImageDetailsService {

    private final AtlasProductRepository atlasProductRepository;
    private final StoredObjectRepository storedObjectRepository;

    public ImageDetailsService(
            AtlasProductRepository atlasProductRepository,
            StoredObjectRepository storedObjectRepository
    ) {
        this.atlasProductRepository = atlasProductRepository;
        this.storedObjectRepository = storedObjectRepository;
    }

    @Transactional(readOnly = true)
    public Optional<ImageDetails> findByProductId(String productId) {
        if (productId == null || productId.isBlank()) {
            return Optional.empty();
        }

        return atlasProductRepository.findByProductId(productId.trim())
                .map(this::mapToDetails);
    }

    private ImageDetails mapToDetails(AtlasProduct product) {
        Optional<StoredObject> browseObject = storedObjectRepository
                .findByAtlasProductAndKind(product, StoredObjectKind.BROWSE)
                .filter(storedObject -> storedObject.getStatus() == StoredObjectStatus.STORED);

        return new ImageDetails(
                product.getProductId(),
                product.getAtlasProductType(),
                product.getAtlasMissionName(),
                product.getInstrumentId(),
                product.getInstrumentHostId(),
                product.getAtlasSpacecraftName(),
                product.getTargetName(),
                product.getStartTime(),
                product.getStopTime(),
                product.getAtlasLabelUrl(),
                product.getAtlasDataUrl(),
                product.getAtlasBrowseUrl(),
                product.getAtlasThumbnailUrl(),
                product.getFetchedAt(),
                browseObject.map(StoredObject::getBucket).orElse(null),
                browseObject.map(StoredObject::getObjectKey).orElse(null)
        );
    }
}
