package com.sreeselvanindustries;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SreeSelvanIndustriesApplication {

    public static void main(String[] args) {
        SpringApplication.run(SreeSelvanIndustriesApplication.class, args);
    }
}
