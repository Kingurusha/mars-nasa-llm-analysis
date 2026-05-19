package cz.cvut.fel.mars.serviceweb.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "external-services.analysis")
public record AnalysisServiceProperties(
        @NotBlank String baseUrl,

        @Min(1)
        int requestTimeoutSeconds
) {
}
