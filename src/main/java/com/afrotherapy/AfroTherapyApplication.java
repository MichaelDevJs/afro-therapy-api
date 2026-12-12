package com.afrotherapy;

import com.afrotherapy.config.AfroTherapyProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AfroTherapyProperties.class)
public class AfroTherapyApplication {

    public static void main(String[] args) {
        SpringApplication.run(AfroTherapyApplication.class, args);
    }
}
