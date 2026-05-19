package cz.cvut.fel.mars.servicedata.ingestion.etl.extract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.cvut.fel.mars.servicedata.ingestion.domain.IngestionProfile;
import cz.cvut.fel.mars.servicedata.ingestion.etl.config.AtlasIngestionProperties;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AtlasSearchExtractor {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final AtlasIngestionProperties atlasIngestionProperties;
    private static final Logger log = LoggerFactory.getLogger(AtlasSearchExtractor.class);

    public AtlasSearchExtractor(
            HttpClient httpClient,
            ObjectMapper objectMapper,
            AtlasIngestionProperties atlasIngestionProperties
    ) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.atlasIngestionProperties = atlasIngestionProperties;
    }

    public AtlasExtractPage extract(AtlasExtractRequest atlasExtractRequest) {
        IngestionProfile profile = atlasExtractRequest.profile();

        int rows = (atlasExtractRequest.rowsOverride() != null && atlasExtractRequest.rowsOverride() > 0)
                ? atlasExtractRequest.rowsOverride()
                : Optional.ofNullable(profile.getRows()).orElse(20);

        URI uri = buildUri(
                profile,
                atlasExtractRequest.start(),
                rows,
                atlasExtractRequest.extraFq(),
                atlasExtractRequest.extraParams()
        );

        log.debug("Extracting Atlas page for profile={} uri={}", atlasExtractRequest.profileKey(), uri);

        HttpRequest request = HttpRequest.newBuilder(uri)
                .GET()
                .header("Accept", "application/json")
                .build();

        try {
            HttpResponse<String> httpResponse = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (httpResponse.statusCode() != 200) {
                throw new IllegalStateException(
                        "Atlas API status=" + httpResponse.statusCode()
                                + ", uri=" + uri
                                + ", body=" + httpResponse.body()
                );
            }

            JsonNode root = objectMapper.readTree(httpResponse.body());
            JsonNode response = root.path("response");
            JsonNode docsNode = response.path("docs");

            List<JsonNode> docs = new ArrayList<>();

            if (docsNode.isArray()) {
                for (JsonNode docNode : docsNode) {
                    docs.add(docNode);
                }
            }

            long numFound = response.path("numFound").asLong(0);

            String lastProductIdOnPage = null;

            if (!docs.isEmpty()) {
                JsonNode lastProductNode = docs.get(docs.size() - 1);
                lastProductIdOnPage = lastProductNode.path("PRODUCT_ID").asText(null);
            }

            return new AtlasExtractPage(docs, lastProductIdOnPage, numFound);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to parse Atlas API JSON", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Atlas API call interrupted", e);
        }
    }

    private URI buildUri(
            IngestionProfile profile,
            Integer start,
            int rows,
            List<String> extraFq,
            Map<String, String> extraParams
    ) {
        if (atlasIngestionProperties.getBaseUrl() == null) {
            throw new IllegalStateException("atlas.ingestion.base-url is not configured");
        }

        List<Map.Entry<String, String>> params = new ArrayList<>();

        params.add(Map.entry("q", normalizeQ(profile.getQ())));
        params.add(Map.entry("rows", String.valueOf(rows)));
        params.add(Map.entry("wt", "json"));
        params.add(Map.entry("start", String.valueOf(normalizeStart(start))));

        if (profile.getFl() != null && !profile.getFl().isEmpty()) {
            params.add(Map.entry("fl", String.join(",", profile.getFl())));
        }

        if (profile.getFq() != null && !profile.getFq().isEmpty()) {
            for (String fq : profile.getFq()) {
                if (fq != null && !fq.isBlank()) {
                    params.add(Map.entry("fq", fq.trim()));
                }
            }
        }

        if (extraParams != null && !extraParams.isEmpty()) {
            for (var extraParam : extraParams.entrySet()) {
                if (extraParam.getKey() != null && extraParam.getValue() != null) {
                    params.add(Map.entry(extraParam.getKey(), extraParam.getValue()));
                }
            }
        }

        if (extraFq != null && !extraFq.isEmpty()) {
            for (String fq : extraFq) {
                if (fq != null && !fq.isBlank()) {
                    params.add(Map.entry("fq", fq.trim()));
                }
            }
        }

        String query = encodeParams(params);

        return URI.create(atlasIngestionProperties.getBaseUrl().toString() + "?" + query);
    }

    private String normalizeQ(String q) {
        if (q == null || q.isBlank()) {
            return "*:*";
        }

        return q.trim();
    }

    private static String encodeParams(List<Map.Entry<String, String>> params) {
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < params.size(); i++) {
            var p = params.get(i);

            if (i > 0) {
                result.append("&");
            }

            result.append(URLEncoder.encode(p.getKey(), StandardCharsets.UTF_8))
                    .append("=")
                    .append(URLEncoder.encode(p.getValue(), StandardCharsets.UTF_8));
        }

        return result.toString();
    }
    private int normalizeStart(Integer start) {
        if (start == null || start < 0) {
            return 0;
        }

        return start;
    }
}
