package cz.cvut.fel.mars.servicedata.ingestion.etl.load;

import org.springframework.stereotype.Component;

import java.net.URI;

@Component
public class ImageDownloadUrlNormalizer {

    private static final String LEGACY_PDS_IMAGE_HOST = "pdsimg.jpl.nasa.gov";
    private static final String CURRENT_PDS_IMAGE_HOST = "pds-imaging.jpl.nasa.gov";

    public String normalize(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }

        try {
            URI uri = URI.create(url.trim());

            String scheme = uri.getScheme() == null ? "https" : uri.getScheme();
            String host = normalizeHost(uri.getHost());
            String path = normalizePath(uri.getRawPath());

            URI normalizedUri = new URI(
                    scheme,
                    uri.getUserInfo(),
                    host,
                    uri.getPort(),
                    path,
                    uri.getRawQuery(),
                    uri.getRawFragment()
            );

            return normalizedUri.toString();
        } catch (Exception e) {
            return url.trim();
        }
    }

    private String normalizeHost(String host) {
        if (host == null || host.isBlank()) {
            return host;
        }

        if (LEGACY_PDS_IMAGE_HOST.equalsIgnoreCase(host)) {
            return CURRENT_PDS_IMAGE_HOST;
        }

        return host;
    }

    private String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return path;
        }

        String normalized = path;

        while (normalized.contains("//")) {
            normalized = normalized.replace("//", "/");
        }

        return normalized;
    }
}
