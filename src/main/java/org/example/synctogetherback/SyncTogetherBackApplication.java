package org.example.synctogetherback;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SyncTogetherBackApplication {

    public static void main(String[] args) {
        SpringApplication.run(SyncTogetherBackApplication.class, args);
    }

}
