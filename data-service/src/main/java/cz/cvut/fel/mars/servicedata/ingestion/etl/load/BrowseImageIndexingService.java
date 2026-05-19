package cz.cvut.fel.mars.servicedata.ingestion.etl.load;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.vector.service.VectorIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class BrowseImageIndexingService {

    private static final Logger log = LoggerFactory.getLogger(BrowseImageIndexingService.class);

    private final VectorIndexService vectorIndexService;

    public BrowseImageIndexingService(VectorIndexService vectorIndexService) {
        this.vectorIndexService = vectorIndexService;
    }

    public void indexIfBrowseImage(
            AtlasProduct atlasProduct,
            StoredObjectKind kind,
            byte[] bytes,
            String bucket,
            String objectKey
    ) {
        if (kind != StoredObjectKind.BROWSE) {
            return;
        }

        try {
            vectorIndexService.indexProductImage(
                    atlasProduct,
                    bytes,
                    bucket,
                    objectKey,
                    kind
            );
        } catch (Exception e) {
            log.warn(
                    "Failed vector indexing: productId={}, kind={}, objectKey={}",
                    atlasProduct.getProductId(),
                    kind,
                    objectKey,
                    e
            );
        }
    }
}
