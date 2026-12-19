package com.intelliassist;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the backend.
 *
 * @SpringBootApplication = @Configuration + @EnableAutoConfiguration + @ComponentScan.
 * It scans every class under com.intelliassist for @Component/@Service/@Repository/@RestController.
 *
 * @ConfigurationPropertiesScan finds our @ConfigurationProperties records (JwtProperties, GeminiProperties ...).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class IntelliAssistApplication {

    public static void main(String[] args) {
        SpringApplication.run(IntelliAssistApplication.class, args);
    }
}
