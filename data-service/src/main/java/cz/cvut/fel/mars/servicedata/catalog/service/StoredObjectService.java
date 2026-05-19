package cz.cvut.fel.mars.servicedata.catalog.service;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObject;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectStatus;
import cz.cvut.fel.mars.servicedata.catalog.repository.StoredObjectRepository;
import io.minio.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Instant;

@Service
@Transactional
public class StoredObjectService {
    private final StoredObjectRepository storedObjectRepository;
    private final MinioClient minioClient;

    public record ObjectData(byte[] bytes, String contentType) {}

    public ObjectData getObjectBytes(String bucket, String objectKey) {
        try {
            String contentType = "application/octet-stream";
            try {
                var stat = minioClient.statObject(
                        StatObjectArgs.builder()
                                .bucket(bucket)
                                .object(objectKey)
                                .build()
                );
                if (stat != null && stat.contentType() != null && !stat.contentType().isBlank()) {
                    contentType = stat.contentType();
                }
            } catch (Exception ignored) {
            }

            try (var stream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectKey)
                            .build()
            )) {
                byte[] bytes = stream.readAllBytes();
                return new ObjectData(bytes, contentType);
            }

        } catch (Exception e) {
            throw new IllegalStateException("MinIO getObject failed: bucket=" + bucket + ", key=" + objectKey, e);
        }
    }

    public StoredObjectService(StoredObjectRepository storedObjectRepository, MinioClient minioClient) {
        this.storedObjectRepository = storedObjectRepository;
        this.minioClient = minioClient;
    }

    public void ensureBucketExists(String bucket){
        try{
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if(!exists){
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception e){
            throw new IllegalStateException("MinIO bucket check/create failed: " + bucket, e);
        }
    }

    public void putObject(String bucket, String objectKey, InputStream data, long contentLengthOrMinus1, String contentType){
        try{
            ensureBucketExists(bucket);
            PutObjectArgs.Builder builder = PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(data, contentLengthOrMinus1, 10 * 1024 * 1024);
            if(contentType!=null && !contentType.isEmpty()){
                builder.contentType(contentType);
            }
            minioClient.putObject(builder.build());
        } catch (Exception e){
            throw new IllegalStateException("MinIO putObject failed: bucket=" + bucket + ", key=" + objectKey, e);
        }
    }

    public StoredObject upsert(AtlasProduct atlasProduct, StoredObjectKind storedObjectKind, String bucket,
                               String objectKey, String sourceUrl, StoredObjectStatus storedObjectStatus){
        StoredObject storedObject = storedObjectRepository.findByAtlasProductAndKind(atlasProduct, storedObjectKind)
                .orElseGet(() -> {
                    StoredObject newStoredObject = new StoredObject();
                    newStoredObject.setAtlasProduct(atlasProduct);
                    newStoredObject.setKind(storedObjectKind);
                    newStoredObject.setCreatedAt(Instant.now());
                    return newStoredObject;
                });
        storedObject.setBucket(bucket);
        storedObject.setObjectKey(objectKey);
        storedObject.setSourceUrl(sourceUrl);
        storedObject.setStatus(storedObjectStatus);
        return storedObjectRepository.save(storedObject);
    }
}
