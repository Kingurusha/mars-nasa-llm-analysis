package cz.cvut.fel.mars.servicedata.catalog.storage;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
public class ObjectKeyBuilder {
    public String build(AtlasProduct atlasProduct, StoredObjectKind kind, String sourceUrl){
        String host = safe(atlasProduct.getInstrumentHostId(), "unknown_host");
        String instrument = safe(atlasProduct.getInstrumentId(), "unknown_instrument");
        String type = safe(atlasProduct.getAtlasProductType(), "unknown_type");
        String productId = safe(atlasProduct.getProductId(), "unknown_product_id");

        String extension = guessExtension(sourceUrl);
        String fullFileName = kind.name().toLowerCase() + extension;

        return sanitize(host) + "/"
                + sanitize(instrument) + "/"
                + sanitize(type) + "/"
                + sanitize(productId)  + "/"
                + fullFileName;
    }

    private String safe(String v, String fallback) {
        return (v == null || v.isBlank()) ? fallback : v;
    }

    private String sanitize(String s) {
        return s.replaceAll("[^a-zA-Z0-9._-]+", "_");
    }

    private String guessExtension(String url) {
        if (url == null || url.isBlank()) return "";
        try {
            String path = URI.create(url).getPath();
            if (path == null) return "";
            int idx = path.lastIndexOf('.');
            if (idx < 0 || idx == path.length() - 1) return "";
            String ext = path.substring(idx);
            if (ext.length() > 10) return "";
            return ext;
        } catch (Exception e) {
            return "";
        }
    }
}
