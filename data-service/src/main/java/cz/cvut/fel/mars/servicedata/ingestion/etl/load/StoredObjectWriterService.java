package cz.cvut.fel.mars.servicedata.ingestion.etl.load;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectStatus;
import cz.cvut.fel.mars.servicedata.catalog.service.StoredObjectService;
import cz.cvut.fel.mars.servicedata.catalog.storage.MinioStorageProperties;
import cz.cvut.fel.mars.servicedata.catalog.storage.ObjectKeyBuilder;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;

@Service
public class StoredObjectWriterService {

    private final StoredObjectService storedObjectService;
    private final MinioStorageProperties minioStorageProperties;
    private final ObjectKeyBuilder objectKeyBuilder;

    public StoredObjectWriterService(
            StoredObjectService storedObjectService,
            MinioStorageProperties minioStorageProperties,
            ObjectKeyBuilder objectKeyBuilder
    ) {
        this.storedObjectService = storedObjectService;
        this.minioStorageProperties = minioStorageProperties;
        this.objectKeyBuilder = objectKeyBuilder;
    }

    public StoredObjectWriteTarget buildTarget(
            AtlasProduct atlasProduct,
            StoredObjectKind kind,
            String sourceUrl
    ) {
        String bucket = requireBucket();
        String objectKey = objectKeyBuilder.build(atlasProduct, kind, sourceUrl);

        return new StoredObjectWriteTarget(
                bucket,
                objectKey
        );
    }

    public void writeStoredObject(
            AtlasProduct atlasProduct,
            StoredObjectKind kind,
            StoredObjectWriteTarget target,
            DownloadedObject downloadedObject
    ) {
        storedObjectService.putObject(
                target.bucket(),
                target.objectKey(),
                new ByteArrayInputStream(downloadedObject.bytes()),
                downloadedObject.bytes().length,
                downloadedObject.contentType()
        );

        markStored(
                atlasProduct,
                kind,
                target,
                downloadedObject.normalizedUrl()
        );
    }

    public void markStored(
            AtlasProduct atlasProduct,
            StoredObjectKind kind,
            StoredObjectWriteTarget target,
            String sourceUrl
    ) {
        storedObjectService.upsert(
                atlasProduct,
                kind,
                target.bucket(),
                target.objectKey(),
                sourceUrl,
                StoredObjectStatus.STORED
        );
    }

    public void markSkipped(
            AtlasProduct atlasProduct,
            StoredObjectKind kind,
            StoredObjectWriteTarget target,
            String sourceUrl
    ) {
        storedObjectService.upsert(
                atlasProduct,
                kind,
                target.bucket(),
                target.objectKey(),
                sourceUrl,
                StoredObjectStatus.SKIPPED
        );
    }

    public void markFailed(
            AtlasProduct atlasProduct,
            StoredObjectKind kind,
            StoredObjectWriteTarget target,
            String sourceUrl
    ) {
        storedObjectService.upsert(
                atlasProduct,
                kind,
                target.bucket(),
                target.objectKey(),
                sourceUrl,
                StoredObjectStatus.FAILED
        );
    }

    private String requireBucket() {
        String bucket = minioStorageProperties.getBucket();

        if (bucket == null || bucket.isBlank()) {
            throw new IllegalStateException("atlas.minio.bucket is not configured");
        }

        return bucket;
    }

    public record StoredObjectWriteTarget(
            String bucket,
            String objectKey
    ) {
    }
}
