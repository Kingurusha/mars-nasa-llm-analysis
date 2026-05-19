package cz.cvut.fel.mars.servicedata.ingestion.etl.load;

import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import cz.cvut.fel.mars.servicedata.infrastructure.http.HttpDownloader;
import org.springframework.stereotype.Service;

import java.io.InputStream;

@Service
public class AtlasObjectDownloadService {

    private final HttpDownloader httpDownloader;
    private final ImageQualityValidator imageQualityValidator;
    private final ImageDownloadUrlValidator imageDownloadUrlValidator;
    private final ImageDownloadUrlNormalizer imageDownloadUrlNormalizer;

    public AtlasObjectDownloadService(
            HttpDownloader httpDownloader,
            ImageQualityValidator imageQualityValidator,
            ImageDownloadUrlValidator imageDownloadUrlValidator,
            ImageDownloadUrlNormalizer imageDownloadUrlNormalizer
    ) {
        this.httpDownloader = httpDownloader;
        this.imageQualityValidator = imageQualityValidator;
        this.imageDownloadUrlValidator = imageDownloadUrlValidator;
        this.imageDownloadUrlNormalizer = imageDownloadUrlNormalizer;
    }

    public DownloadedObject download(String originalUrl, StoredObjectKind kind) {
        String normalizedUrl = imageDownloadUrlNormalizer.normalize(originalUrl);

        validateUrl(normalizedUrl, kind);

        HttpDownloader.DownloadedStream downloadedStream = httpDownloader.download(normalizedUrl);

        byte[] bytes = readAllBytes(downloadedStream);

        validateBytes(bytes, kind, normalizedUrl);

        return new DownloadedObject(
                originalUrl,
                normalizedUrl,
                bytes,
                downloadedStream.contentType()
        );
    }

    private void validateUrl(String normalizedUrl, StoredObjectKind kind) {
        if (isImageObject(kind) && !imageDownloadUrlValidator.isDirectImageUrl(normalizedUrl)) {
            throw new SkippedObjectException(
                    "BROWSE_URL_IS_NOT_DIRECT_IMAGE_FILE",
                    normalizedUrl
            );
        }
    }

    private byte[] readAllBytes(HttpDownloader.DownloadedStream downloadedStream) {
        try (InputStream inputStream = downloadedStream.stream()) {
            return inputStream.readAllBytes();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read downloaded stream", e);
        }
    }

    private void validateBytes(byte[] bytes, StoredObjectKind kind, String normalizedUrl) {
        if (bytes.length == 0) {
            throw new SkippedObjectException(
                    "EMPTY_FILE",
                    normalizedUrl
            );
        }

        if (!isImageObject(kind)) {
            return;
        }

        ImageQualityValidator.ImageQualityResult qualityResult = imageQualityValidator.validate(bytes);

        if (!qualityResult.valid()) {
            throw new SkippedObjectException(
                    buildImageQualitySkipReason(qualityResult),
                    normalizedUrl
            );
        }
    }

    private String buildImageQualitySkipReason(ImageQualityValidator.ImageQualityResult qualityResult) {
        return qualityResult.reason()
                + ", width=" + qualityResult.width()
                + ", height=" + qualityResult.height()
                + ", luminanceStdDev=" + qualityResult.luminanceStdDev()
                + ", uniqueSampleColors=" + qualityResult.uniqueSampleColors();
    }

    private boolean isImageObject(StoredObjectKind kind) {
        return kind == StoredObjectKind.THUMBNAIL || kind == StoredObjectKind.BROWSE;
    }
}
