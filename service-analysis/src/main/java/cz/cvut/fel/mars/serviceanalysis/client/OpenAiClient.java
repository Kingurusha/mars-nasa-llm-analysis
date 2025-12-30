package cz.cvut.fel.mars.serviceanalysis.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Base64;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiClient {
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
    public Mono<String> analyzeImage(byte[] imageBytes, String question) {
        String b64 = Base64.getEncoder().encodeToString(imageBytes);
        String dataUrl = "data:image/jpeg;base64," + b64;

        Map<String, Object> body = Map.of(
                "model", model,
                "input", List.of(
                        Map.of(
                                "role", "user",
                                "content", List.of(
                                        Map.of("type", "input_text", "text", (question == null || question.isBlank())
                                                ? "Проанализируй изображение и кратко опиши что на нём."
                                                : question),
                                        Map.of("type", "input_image", "image_url", dataUrl)
                                )
                        )
                )
        );

        return webClient.post()
                .uri("/responses")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(body)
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
                .map(this::extractTextFromResponses);

    }

    @SuppressWarnings("unchecked")
    private String extractTextFromResponses(Map<?, ?> root) {
        Object outputText = root.get("output_text");
        if (outputText instanceof String s && !s.isBlank()) return s;

        Object output = root.get("output");
        if (output instanceof List<?> outList && !outList.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (Object item : outList) {
                if (item instanceof Map<?, ?> m) {
                    Object content = m.get("content");
                    if (content instanceof List<?> cl) {
                        for (Object c : cl) {
                            if (c instanceof Map<?, ?> cm) {
                                Object type = cm.get("type");
                                Object text = cm.get("text");
                                if ("output_text".equals(type) && text instanceof String ts) {
                                    sb.append(ts);
                                }
                            }
                        }
                    }
                }
            }
            String res = sb.toString().trim();
            if (!res.isEmpty()) return res;
        }
        return "No text extracted from model response.";
    }
}
