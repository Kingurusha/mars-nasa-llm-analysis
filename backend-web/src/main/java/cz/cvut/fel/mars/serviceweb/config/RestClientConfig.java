package cz.cvut.fel.mars.serviceweb.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Bean
    @Qualifier("catalogRestClient")
    public RestClient catalogRestClient(
            RestClient.Builder builder,
            CatalogServiceProperties properties
    ) {
        return builder
                .baseUrl(properties.baseUrl())
                .requestFactory(createRequestFactory(properties.requestTimeoutSeconds()))
                .build();
    }

    @Bean
    @Qualifier("analysisRestClient")
    public RestClient analysisRestClient(
            RestClient.Builder builder,
            AnalysisServiceProperties properties
    ) {
        return builder
                .baseUrl(properties.baseUrl())
                .requestFactory(createRequestFactory(properties.requestTimeoutSeconds()))
                .build();
    }

    private SimpleClientHttpRequestFactory createRequestFactory(int timeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();

        Duration timeout = Duration.ofSeconds(timeoutSeconds);

        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);

        return factory;
    }
}
