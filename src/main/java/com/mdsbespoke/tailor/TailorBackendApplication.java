package com.mdsbespoke.tailor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ConfigurationPropertiesScan
// The catalogue repositories are grouped as nested interfaces in CatalogueRepositories.
@EnableJpaRepositories(considerNestedRepositories = true)
public class TailorBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(TailorBackendApplication.class, args);
    }
}
