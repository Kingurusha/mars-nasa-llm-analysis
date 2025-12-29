package cz.cvut.fel.mars.servicedata.service;

import cz.cvut.fel.mars.servicedata.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.domain.StoredObject;
import cz.cvut.fel.mars.servicedata.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.domain.StoredObjectStatus;
import cz.cvut.fel.mars.servicedata.repository.StoredObjectRepository;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class StoredObjectService {
    private final StoredObjectRepository storedObjectRepository;
    private final MinioClient minioClient;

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

    public StoredObject findById(Long id) {
        return storedObjectRepository.findById(id).orElse(null);
    }
    public List<StoredObject> findAll() {
        return storedObjectRepository.findAll();
    }
    public StoredObject save(StoredObject storedObject) {
        return storedObjectRepository.save(storedObject);
    }
    public void deleteById(Long id) {
        storedObjectRepository.deleteById(id);
    }
    public StoredObject update(StoredObject storedObject) {
        return storedObjectRepository.save(storedObject);
    }
}
