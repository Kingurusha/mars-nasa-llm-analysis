package cz.cvut.fel.mars.servicedata.ingestion.etl.load;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.ingestion.etl.transform.DownloadTask;
import cz.cvut.fel.mars.servicedata.ingestion.etl.transform.TransformedAtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.service.AtlasProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AtlasLoadService {

    private static final Logger log = LoggerFactory.getLogger(AtlasLoadService.class);

    private final AtlasProductService atlasProductService;
    private final AtlasObjectDownloadService atlasObjectDownloadService;
    private final StoredObjectWriterService storedObjectWriterService;
    private final BrowseImageIndexingService browseImageIndexingService;

    public AtlasLoadService(
            AtlasProductService atlasProductService,
            AtlasObjectDownloadService atlasObjectDownloadService,
            StoredObjectWriterService storedObjectWriterService,
            BrowseImageIndexingService browseImageIndexingService
    ) {
        this.atlasProductService = atlasProductService;
        this.atlasObjectDownloadService = atlasObjectDownloadService;
        this.storedObjectWriterService = storedObjectWriterService;
        this.browseImageIndexingService = browseImageIndexingService;
    }

    public void loadProduct(String profileKey, TransformedAtlasProduct transformedAtlasProduct) {
        AtlasProduct savedProduct = atlasProductService.upsertByProductId(
                transformedAtlasProduct.atlasProduct()
        );

        for (DownloadTask downloadTask : transformedAtlasProduct.downloadTasks()) {
            processOneTask(profileKey, savedProduct, downloadTask);
        }
    }

    private void processOneTask(
            String profileKey,
            AtlasProduct atlasProduct,
            DownloadTask downloadTask
    ) {
        StoredObjectKind kind = downloadTask.storedObjectKind();
        String originalUrl = downloadTask.url();

        StoredObjectWriterService.StoredObjectWriteTarget target =
                storedObjectWriterService.buildTarget(
                        atlasProduct,
                        kind,
                        originalUrl
                );

        try {
            DownloadedObject downloadedObject = atlasObjectDownloadService.download(
                    originalUrl,
                    kind
            );

            storedObjectWriterService.writeStoredObject(
                    atlasProduct,
                    kind,
                    target,
                    downloadedObject
            );

            browseImageIndexingService.indexIfBrowseImage(
                    atlasProduct,
                    kind,
                    downloadedObject.bytes(),
                    target.bucket(),
                    target.objectKey()
            );
        } catch (SkippedObjectException e) {
            String sourceUrl = e.getNormalizedUrl() != null
                    ? e.getNormalizedUrl()
                    : originalUrl;

            storedObjectWriterService.markSkipped(
                    atlasProduct,
                    kind,
                    target,
                    sourceUrl
            );

            log.info(
                    "Skipped object: profileKey={}, productId={}, kind={}, reason={}, url={}",
                    profileKey,
                    atlasProduct.getProductId(),
                    kind,
                    e.getReason(),
                    sourceUrl
            );
        } catch (Exception e) {
            storedObjectWriterService.markFailed(
                    atlasProduct,
                    kind,
                    target,
                    originalUrl
            );

            log.error(
                    "Failed loading object: profileKey={}, productId={}, kind={}, url={}",
                    profileKey,
                    atlasProduct.getProductId(),
                    kind,
                    originalUrl,
                    e
            );
        }
    }
}
