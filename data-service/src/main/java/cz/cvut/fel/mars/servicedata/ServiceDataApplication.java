package cz.cvut.fel.mars.servicedata;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ServiceDataApplication {

	public static void main(String[] args) {
		SpringApplication.run(ServiceDataApplication.class, args);
	}
}
