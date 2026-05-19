package cz.cvut.fel.mars.serviceweb;

import cz.cvut.fel.mars.serviceweb.config.AnalysisServiceProperties;
import cz.cvut.fel.mars.serviceweb.config.CatalogServiceProperties;
import cz.cvut.fel.mars.serviceweb.security.CorsProperties;
import cz.cvut.fel.mars.serviceweb.security.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@EnableConfigurationProperties({
        CatalogServiceProperties.class,
        AnalysisServiceProperties.class,
        JwtProperties.class,
        CorsProperties.class
})
@SpringBootApplication
public class ServiceWebApplication {

	public static void main(String[] args) {
		SpringApplication.run(ServiceWebApplication.class, args);
	}

}
