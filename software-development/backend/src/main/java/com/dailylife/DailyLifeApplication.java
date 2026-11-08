package com.dailylife;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DailyLifeApplication {

    public static void main(String[] args) {
        SpringApplication.run(DailyLifeApplication.class, args);
    }
}
