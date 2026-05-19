package cz.cvut.fel.mars.servicedata.ingestion.etl.load;

import org.springframework.stereotype.Component;

import java.net.URI;

@Component
public class ImageDownloadUrlValidator {

    public boolean isDirectImageUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }

        try {
            URI uri = URI.create(url.trim());
            String path = uri.getPath();

            if (path == null || path.isBlank()) {
                return false;
            }

            String lowerPath = path.toLowerCase();

            return lowerPath.endsWith(".jpg")
                    || lowerPath.endsWith(".jpeg")
                    || lowerPath.endsWith(".png")
                    || lowerPath.endsWith(".webp")
                    || lowerPath.endsWith(".gif");
        } catch (Exception e) {
            return false;
        }
    }
}
