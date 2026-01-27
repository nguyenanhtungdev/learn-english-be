package org.erp.learnenglishbe;

import org.erp.learnenglishbe.config.CorsProps;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(CorsProps.class)
public class LearnEnglishBeApplication {

    public static void main(String[] args) {
        SpringApplication.run(LearnEnglishBeApplication.class, args);
    }

}
