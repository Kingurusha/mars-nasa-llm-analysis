package cz.cvut.fel.mars.servicedata.etl.extract;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "atlas.ingestion")
@Getter
@Setter
public class AtlasIngestionProperties {

    private URI baseUrl;

    private Map<String, Profile> profiles;

    private Integer maxPagesPerRun = 2;

    private Integer maxProductsPerRun = 100;

    @Getter
    @Setter
    public static class Profile {
        private String q = ":";
        private Integer rows = 20;
        private List<String> fq =  new ArrayList<>();
        private String sort = "PRODUCT_ID asc";
        private List<String> fl =  new ArrayList<>();
    }
}
