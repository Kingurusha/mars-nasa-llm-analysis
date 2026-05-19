package cz.cvut.fel.mars.servicedata.ingestion.etl.load;

public record DownloadedObject(
        String originalUrl,
        String normalizedUrl,
        byte[] bytes,
        String contentType
) {
}
