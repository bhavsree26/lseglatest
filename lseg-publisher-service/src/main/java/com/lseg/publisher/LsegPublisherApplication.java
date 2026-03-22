package com.lseg.publisher;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LsegPublisherApplication {

    public static void main(String[] args) {
        SpringApplication.run(LsegPublisherApplication.class, args);
    }
}
