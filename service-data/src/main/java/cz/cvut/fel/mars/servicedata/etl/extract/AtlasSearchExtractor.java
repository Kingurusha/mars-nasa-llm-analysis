package cz.cvut.fel.mars.servicedata.etl.extract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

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

    public AtlasSearchExtractor(HttpClient httpClient, ObjectMapper objectMapper, AtlasIngestionProperties atlasIngestionProperties) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.atlasIngestionProperties = atlasIngestionProperties;
    }

    public AtlasExtractPage extract(AtlasExtractRequest atlasExtractRequest) {
        AtlasIngestionProperties.Profile profile = resolveProfile(atlasExtractRequest.profileKey());
        int rows = (atlasExtractRequest.rowsOverride() != null && atlasExtractRequest.rowsOverride() > 0)
                ? atlasExtractRequest.rowsOverride()
                : Optional.ofNullable(profile.getRows()).orElse(20);
        URI uri = buildUri(profile, atlasExtractRequest.afterProductId(), rows, atlasExtractRequest.extraFq(), atlasExtractRequest.extraParams());
        System.out.println("PROFILE=" + atlasExtractRequest.profileKey() + " URI=" + uri);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .GET()
                .header("Accept", "application/json")
                .build();
        try{
            HttpResponse<String> httpResponse = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (httpResponse.statusCode() != 200) {
                throw new IllegalStateException("Atlas API status=" + httpResponse.statusCode()
                        + ", uri=" + uri
                        + ", body=" + httpResponse.body());
            }
            JsonNode root = objectMapper.readTree(httpResponse.body());
            JsonNode response = root.path("response");
            JsonNode docsNode = response.path("docs");

            List<JsonNode> docs = new ArrayList<>();
            if(docsNode.isArray()) {
                for (JsonNode docNode : docsNode) {
                    docs.add(docNode);
                }
            }
            long numFound = response.path("numFound").asLong(0);
            String lastProductIdOnPage = null;
            if (!docs.isEmpty()){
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
    private AtlasIngestionProperties.Profile resolveProfile(String profileKey) {
        AtlasIngestionProperties.Profile profile = atlasIngestionProperties.getProfiles().get(profileKey);
        if (atlasIngestionProperties.getBaseUrl() == null) {
            throw new IllegalStateException("atlas.ingestion.base-url is not configured");
        }
        if (profile == null) {
            throw new IllegalArgumentException(String.format("Profile %s not found", profileKey));
        } else {
            return profile;
        }
    }
    private URI buildUri(AtlasIngestionProperties.Profile profile,
                         String afterProductId,
                         int rows,
                         List<String> extraFq,
                         Map<String, String> extraParams) {
        List<Map.Entry<String, String>> params = new ArrayList<>();
        params.add(Map.entry("q", profile.getQ() == null || profile.getQ().isBlank() ? "*:*" : profile.getQ()));
        params.add(Map.entry("rows", String.valueOf(rows)));
        params.add(Map.entry("wt", "json"));


        String sort = (profile.getSort() == null || profile.getSort().isBlank()) ? "PRODUCT_ID asc" : profile.getSort();
        params.add(Map.entry("sort", sort));

        if (profile.getFl() != null && !profile.getFl().isEmpty()){
            params.add(Map.entry("fl", String.join(",", profile.getFl())));
        }
        if (profile.getFq() != null && !profile.getFq().isEmpty()){
            for (String fq : profile.getFq()) {
                if (fq != null && !fq.isBlank()) {
                    params.add(Map.entry("fq", fq));
                }
            }
        }
        if (afterProductId != null && !afterProductId.isBlank()){
            if (!sort.startsWith("PRODUCT_ID asc")){
                throw new IllegalStateException("afterProductId is set but sort is not PRODUCT_ID asc. sort=" + sort);
            }
            String rangeFq = "PRODUCT_ID:{" + afterProductId + " TO *}";
            params.add(Map.entry("fq", rangeFq));
        }

        if (extraParams != null && !extraParams.isEmpty()) {
            for (var extraParam : extraParams.entrySet()){
                if (extraParam.getKey() != null && extraParam.getValue() != null){
                    params.add(Map.entry(extraParam.getKey(), extraParam.getValue()));
                }
            }
        }
        if (extraFq != null && !extraFq.isEmpty()) {
            for (String fq : extraFq) {
                if (fq != null && !fq.isBlank()) {
                    params.add(Map.entry("fq", fq));
                }
            }
        }
        String query = encodeParams(params);
        return URI.create(atlasIngestionProperties.getBaseUrl().toString() + "?" + query);
    }
    private static String encodeParams(List<Map.Entry<String, String>> params) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < params.size(); i++) {
            var p  = params.get(i);
            if (i > 0) {
                result.append("&");
            }
            result.append(URLEncoder.encode(p.getKey(), StandardCharsets.UTF_8)).append("=").append(URLEncoder.encode(p.getValue(), StandardCharsets.UTF_8));
        }
        return result.toString();
    }
}
