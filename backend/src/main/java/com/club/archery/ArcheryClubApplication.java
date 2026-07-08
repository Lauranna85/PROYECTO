package com.club.archery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ArcheryClubApplication {

    public static void main(String[] args) {
        SpringApplication.run(ArcheryClubApplication.class, args);
    }
}
