package cz.cvut.fel.mars.serviceanalysis.client;

import cz.cvut.fel.mars.serviceanalysis.api.dto.AnalyzeResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiClient {
    private static final String DEFAULT_MIME_TYPE = "image/jpeg";

    private static final String SYSTEM_PROMPT = """
            You are an image analysis assistant. Answer the user's request primarily based on the provided image.
            Use metadata only as supporting context when it helps clarify the image or improve accuracy.
            Do not invent details that are not visible in the image or supported by metadata.
            If the image is unclear or the request cannot be answered reliably, say so briefly.
            Keep the answer medium-length: informative, focused, and not overly verbose.
            """;

    private final WebClient webClient;
    private final String model;

    public OpenAiClient(@Value("${openai.api-key}") String apiKey,
                        @Value("${openai.model}") String model) {
        this.model = model;
        this.webClient = WebClient.builder()
                .baseUrl("https://api.openai.com/v1")
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
    }

    public Mono<AnalyzeResponse> analyzeImage(
            byte[] imageBytes,
            String mimeType,
            Map<String, Object> metadata,
            String userPrompt
    ) {
        Instant startedAt = Instant.now();

        String safeMimeType = normalizeMimeType(mimeType);
        String dataUrl = "data:%s;base64,%s".formatted(
                safeMimeType,
                Base64.getEncoder().encodeToString(imageBytes)
        );

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("instructions", SYSTEM_PROMPT);
        requestBody.put("input", List.of(
                Map.of(
                        "role", "user",
                        "content", List.of(
                                Map.of(
                                        "type", "input_text",
                                        "text", buildUserText(userPrompt, metadata)
                                ),
                                Map.of(
                                        "type", "input_image",
                                        "image_url", dataUrl,
                                        "detail", "auto"
                                )
                        )
                )
        ));

        return webClient.post()
                .uri("/responses")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .exchangeToMono(resp -> {
                    if (resp.statusCode().isError()) {
                        return resp.bodyToMono(String.class)
                                .defaultIfEmpty("")
                                .flatMap(err -> Mono.error(new RuntimeException(
                                        "OpenAI error " + resp.statusCode().value() + ": " + err
                                )));
                    }
                    return resp.bodyToMono(Map.class);
                })
                .map(root -> toAnalyzeResponse(root, startedAt));
    }

    private String buildUserText(String userPrompt, Map<String, Object> metadata) {
        String prompt = userPrompt == null || userPrompt.isBlank()
                ? "Analyze the image."
                : userPrompt.trim();

        return """
                User request:
                %s

                Metadata:
                %s
                """.formatted(prompt, metadata == null ? "{}" : metadata.toString());
    }

    private String normalizeMimeType(String mimeType) {
        if (mimeType == null || mimeType.isBlank()) {
            return DEFAULT_MIME_TYPE;
        }

        String normalized = mimeType.trim().toLowerCase();

        if (!normalized.startsWith("image/")) {
            return DEFAULT_MIME_TYPE;
        }

        return normalized;
    }

    private AnalyzeResponse toAnalyzeResponse(Map<?, ?> root, Instant startedAt) {
        Instant finishedAt = Instant.now();

        String answer = extractTextFromResponses(root);
        String responseId = asString(root.get("id"));
        String responseModel = asString(root.get("model"));

        Object usageObj = root.get("usage");
        Map<String, Object> usage = usageObj instanceof Map<?, ?> usageMap
                ? copyMap(usageMap)
                : Map.of();

        return new AnalyzeResponse(
                answer,
                responseModel == null || responseModel.isBlank() ? model : responseModel,
                Duration.between(startedAt, finishedAt).toMillis(),
                responseId,
                finishedAt,
                usage
        );
    }

    @SuppressWarnings("unchecked")
    private String extractTextFromResponses(Map<?, ?> root) {
        Object outputText = root.get("output_text");
        if (outputText instanceof String s && !s.isBlank()) {
            return s;
        }

        Object output = root.get("output");
        if (output instanceof List<?> outputList) {
            StringBuilder sb = new StringBuilder();

            for (Object item : outputList) {
                if (item instanceof Map<?, ?> itemMap) {
                    Object content = itemMap.get("content");

                    if (content instanceof List<?> contentList) {
                        for (Object contentItem : contentList) {
                            if (contentItem instanceof Map<?, ?> contentMap) {
                                Object type = contentMap.get("type");
                                Object text = contentMap.get("text");

                                if ("output_text".equals(type) && text instanceof String textValue) {
                                    sb.append(textValue);
                                }
                            }
                        }
                    }
                }
            }

            String result = sb.toString().trim();
            if (!result.isEmpty()) {
                return result;
            }
        }

        return "No text extracted from model response.";
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Map<String, Object> copyMap(Map<?, ?> source) {
        Map<String, Object> result = new LinkedHashMap<>();

        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (entry.getKey() != null) {
                result.put(String.valueOf(entry.getKey()), entry.getValue());
            }
        }

        return result;
    }
}
