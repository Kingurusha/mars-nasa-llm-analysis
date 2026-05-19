package cz.cvut.fel.mars.servicedata.ingestion.etl.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

@ConfigurationProperties(prefix = "atlas.ingestion")
@Getter
@Setter
public class AtlasIngestionProperties {

    private URI baseUrl;
}
