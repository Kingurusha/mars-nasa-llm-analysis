package cz.cvut.fel.mars.servicedata.etl.load;

import cz.cvut.fel.mars.servicedata.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.domain.StoredObject;
import cz.cvut.fel.mars.servicedata.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.domain.StoredObjectStatus;
import cz.cvut.fel.mars.servicedata.etl.transfer.DownloadTask;
import cz.cvut.fel.mars.servicedata.etl.transfer.TransformedAtlasProduct;
import cz.cvut.fel.mars.servicedata.service.AtlasProductService;
import cz.cvut.fel.mars.servicedata.service.StoredObjectService;
import org.springframework.stereotype.Service;

@Service
public class AtlasLoadService {
    private final AtlasProductService atlasProductService;
    private final StoredObjectService storedObjectService;
    private final MinioStorageProperties minioStorageProperties;
    private final ObjectKeyBuilder objectKeyBuilder;
    private final ImageUrlValidator imageUrlValidator;
    private final HttpDownloader httpDownloader;

    public AtlasLoadService(AtlasProductService atlasProductService, StoredObjectService storedObjectService, MinioStorageProperties minioStorageProperties, ObjectKeyBuilder objectKeyBuilder, ImageUrlValidator imageUrlValidator, HttpDownloader httpDownloader) {
        this.atlasProductService = atlasProductService;
        this.storedObjectService = storedObjectService;
        this.minioStorageProperties = minioStorageProperties;
        this.objectKeyBuilder = objectKeyBuilder;
        this.imageUrlValidator = imageUrlValidator;
        this.httpDownloader = httpDownloader;
    }

    public void loadProduct(String profileKey, TransformedAtlasProduct transformedAtlasProduct){
        AtlasProduct saved = atlasProductService.upsertByProductId(transformedAtlasProduct.atlasProduct());
        for (DownloadTask downloadTask: transformedAtlasProduct.downloadTasks()){
            processOneTask(profileKey, saved, downloadTask);
        }
    }

    public void processOneTask(String profileKey, AtlasProduct atlasProduct, DownloadTask downloadTask){
        StoredObjectKind kind = downloadTask.storedObjectKind();
        String bucket = requireBucket();
        String url = downloadTask.url();
        String objectKey = objectKeyBuilder.build(atlasProduct, kind, bucket);
        if (kind == StoredObjectKind.THUMBNAIL || kind == StoredObjectKind.BROWSE){
            // Boolean check = imageUrlValidator.check(url, kind); TODO
            if (false){
                StoredObject storedObject = storedObjectService.upsert(atlasProduct, kind, bucket,
                        objectKey, url, StoredObjectStatus.SKIPPED);
                return;
            }
        }
        try{
            HttpDownloader.downloadedStream ds = httpDownloader.download(url);
            long len = (ds.contentLength() == null) ? -1 : ds.contentLength();
            storedObjectService.putObject(bucket, objectKey, ds.stream(), len, ds.contentType());

            storedObjectService.upsert(atlasProduct, kind, bucket, objectKey, url, StoredObjectStatus.STORED);
        } catch (Exception e){
            storedObjectService.upsert(atlasProduct, kind, bucket, objectKey, url, StoredObjectStatus.FAILED);
        }
    }

    public String requireBucket(){
        String bucket = minioStorageProperties.getBucket();
        if (bucket == null || bucket.isEmpty()){
            throw new IllegalStateException("atlas.minio.bucket is not configured");
        }
        return bucket;
    }
}
